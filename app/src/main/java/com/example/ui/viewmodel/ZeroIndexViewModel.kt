package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AssistantMode
import com.example.ai.ZeroIndexNetworkClient
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ChatSessionEntity
import com.example.data.local.ZeroIndexDatabase
import com.example.data.preferences.ThemeMode
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.ChatRepository
import com.example.util.AttachmentHelper
import com.example.util.PendingAttachment
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "ZeroIndexViewModel"

sealed interface GenerationUiState {
    data object Idle : GenerationUiState
    data object Loading : GenerationUiState
    data class Streaming(val partialText: String) : GenerationUiState
    data class Error(val message: String) : GenerationUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class ZeroIndexViewModel(application: Application) : AndroidViewModel(application) {

    private val database = ZeroIndexDatabase.getInstance(application)
    private val networkClient = ZeroIndexNetworkClient()
    private val repository = ChatRepository(database.chatDao(), networkClient)
    private val preferencesRepository = UserPreferencesRepository(application)

    val sessions: StateFlow<List<ChatSessionEntity>> = repository.observeSessions()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val themeMode: StateFlow<ThemeMode> = preferencesRepository.themeMode
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ThemeMode.DARK
        )

    private val _activeSessionId = MutableStateFlow<Long?>(null)
    val activeSessionId: StateFlow<Long?> = _activeSessionId.asStateFlow()

    val messages: StateFlow<List<ChatMessageEntity>> = _activeSessionId
        .flatMapLatest { sessionId ->
            if (sessionId == null) flowOf(emptyList())
            else repository.observeMessages(sessionId)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _selectedMode = MutableStateFlow(AssistantMode.GENERAL)
    val selectedMode: StateFlow<AssistantMode> = _selectedMode.asStateFlow()

    private val _inputText = MutableStateFlow("")
    val inputText: StateFlow<String> = _inputText.asStateFlow()

    private val _pendingAttachment = MutableStateFlow<PendingAttachment?>(null)
    val pendingAttachment: StateFlow<PendingAttachment?> = _pendingAttachment.asStateFlow()

    private val _generationState = MutableStateFlow<GenerationUiState>(GenerationUiState.Idle)
    val generationState: StateFlow<GenerationUiState> = _generationState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private var activeGenerationJob: Job? = null

    fun onInputTextChanged(text: String) {
        _inputText.value = text
    }

    fun appendVoiceInput(spokenText: String) {
        val current = _inputText.value.trim()
        _inputText.value = if (current.isEmpty()) spokenText else "$current $spokenText"
    }

    fun showTransientMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun clearTransientMessage() {
        _snackbarMessage.value = null
    }

    fun selectMode(mode: AssistantMode) {
        _selectedMode.value = mode
        val sessionId = _activeSessionId.value
        if (sessionId != null) {
            viewModelScope.launch {
                repository.updateSessionMode(sessionId, mode)
            }
        }
    }

    fun startNewChat() {
        activeGenerationJob?.cancel()
        activeGenerationJob = null
        _activeSessionId.value = null
        _generationState.value = GenerationUiState.Idle
        _pendingAttachment.value = null
    }

    fun selectSession(sessionId: Long) {
        activeGenerationJob?.cancel()
        activeGenerationJob = null
        _generationState.value = GenerationUiState.Idle
        _pendingAttachment.value = null
        _activeSessionId.value = sessionId

        viewModelScope.launch {
            val session = repository.getSessionById(sessionId)
            if (session != null) {
                _selectedMode.value = AssistantMode.fromNameOrDefault(session.modeName)
            }
        }
    }

    fun attachImageUri(uri: Uri) {
        viewModelScope.launch {
            val imageAttachment = AttachmentHelper.loadAndCacheImage(getApplication(), uri)
            if (imageAttachment != null) {
                _pendingAttachment.value = imageAttachment
            } else {
                showTransientMessage("Görsel yüklenemedi. Lütfen tekrar deneyin.")
            }
        }
    }

    fun attachTextFileUri(uri: Uri) {
        viewModelScope.launch {
            val fileAttachment = AttachmentHelper.loadTextFile(getApplication(), uri)
            if (fileAttachment != null) {
                _pendingAttachment.value = fileAttachment
            } else {
                showTransientMessage("Dosya okunamadı. Lütfen geçerli bir metin veya kod dosyası seçin.")
            }
        }
    }

    fun removePendingAttachment() {
        _pendingAttachment.value = null
    }

    fun sendMessage(explicitPrompt: String? = null) {
        val rawPrompt = (explicitPrompt ?: _inputText.value).trim()
        val attachment = _pendingAttachment.value
        if (rawPrompt.isEmpty() && attachment == null) return
        if (_generationState.value is GenerationUiState.Loading ||
            _generationState.value is GenerationUiState.Streaming
        ) {
            return
        }

        val currentMode = _selectedMode.value
        _inputText.value = ""
        _pendingAttachment.value = null

        activeGenerationJob?.cancel()
        activeGenerationJob = viewModelScope.launch {
            val isNewSession = _activeSessionId.value == null
            val initialTitle = rawPrompt
                .ifBlank { attachment?.displayName ?: "Yeni Sohbet" }
                .replace("\n", " ")
                .take(40)

            val sessionId = _activeSessionId.value ?: repository.createSession(
                title = initialTitle,
                mode = currentMode
            ).also { createdId ->
                _activeSessionId.value = createdId
            }

            val historyBeforeCurrent = repository.getMessagesOnce(sessionId)

            val imageAttachment = attachment as? PendingAttachment.ImageAttachment
            val fileAttachment = attachment as? PendingAttachment.TextFileAttachment

            val displayMessageText = rawPrompt.ifBlank {
                when (attachment) {
                    is PendingAttachment.ImageAttachment -> "Bu görseli analiz et."
                    is PendingAttachment.TextFileAttachment -> "Bu dosyayı incele: ${attachment.displayName}"
                    null -> ""
                }
            }

            repository.saveMessage(
                ChatMessageEntity(
                    sessionId = sessionId,
                    role = "user",
                    content = displayMessageText,
                    attachmentName = attachment?.displayName,
                    attachmentType = when (attachment) {
                        is PendingAttachment.ImageAttachment -> "image"
                        is PendingAttachment.TextFileAttachment -> "file"
                        null -> null
                    },
                    attachmentImageUri = imageAttachment?.localFilePath,
                    attachmentTextContent = fileAttachment?.content
                )
            )

            if (isNewSession && rawPrompt.isNotBlank()) {
                launch {
                    val smartTitle = repository.generateSmartTitle(rawPrompt)
                    repository.renameSession(sessionId, smartTitle)
                }
            }

            executeStreamingReply(
                sessionId = sessionId,
                mode = currentMode,
                historyBeforeCurrent = historyBeforeCurrent,
                promptText = displayMessageText,
                attachedImage = imageAttachment?.bitmap,
                attachedFileName = fileAttachment?.displayName,
                attachedFileContent = fileAttachment?.content
            )
        }
    }

    fun regenerateLastResponse() {
        val sessionId = _activeSessionId.value ?: return
        if (_generationState.value is GenerationUiState.Loading ||
            _generationState.value is GenerationUiState.Streaming
        ) {
            return
        }

        activeGenerationJob?.cancel()
        activeGenerationJob = viewModelScope.launch {
            val currentMessages = repository.getMessagesOnce(sessionId)
            if (currentMessages.isEmpty()) return@launch

            val lastMessage = currentMessages.last()
            val trimmedMessages = if (lastMessage.role == "model") {
                repository.deleteMessage(lastMessage.id)
                currentMessages.dropLast(1)
            } else {
                currentMessages
            }

            val lastUserMessage = trimmedMessages.lastOrNull { it.role == "user" } ?: return@launch
            val historyBeforeLastUser = trimmedMessages.dropLast(1)

            val reloadedBitmap = lastUserMessage.attachmentImageUri?.let { path ->
                AttachmentHelper.loadBitmapFromPath(path)
            }

            executeStreamingReply(
                sessionId = sessionId,
                mode = _selectedMode.value,
                historyBeforeCurrent = historyBeforeLastUser,
                promptText = lastUserMessage.content,
                attachedImage = reloadedBitmap,
                attachedFileName = if (lastUserMessage.attachmentType == "file") lastUserMessage.attachmentName else null,
                attachedFileContent = lastUserMessage.attachmentTextContent
            )
        }
    }

    fun stopGeneration() {
        val sessionId = _activeSessionId.value
        val currentState = _generationState.value
        activeGenerationJob?.cancel()
        activeGenerationJob = null
        _generationState.value = GenerationUiState.Idle

        if (sessionId != null && currentState is GenerationUiState.Streaming && currentState.partialText.isNotBlank()) {
            viewModelScope.launch {
                repository.saveMessage(
                    ChatMessageEntity(
                        sessionId = sessionId,
                        role = "model",
                        content = currentState.partialText.trim()
                    )
                )
            }
        }
    }

    fun renameSession(sessionId: Long, newTitle: String) {
        viewModelScope.launch {
            repository.renameSession(sessionId, newTitle)
        }
    }

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch {
            if (_activeSessionId.value == sessionId) {
                startNewChat()
            }
            repository.deleteSession(sessionId)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            startNewChat()
            repository.clearAllHistory()
            showTransientMessage("Tüm sohbet geçmişi temizlendi.")
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    private suspend fun executeStreamingReply(
        sessionId: Long,
        mode: AssistantMode,
        historyBeforeCurrent: List<ChatMessageEntity>,
        promptText: String,
        attachedImage: android.graphics.Bitmap?,
        attachedFileName: String?,
        attachedFileContent: String?
    ) {
        _generationState.value = GenerationUiState.Loading
        try {
            val finalReply = repository.streamAssistantReply(
                mode = mode,
                historyMessages = historyBeforeCurrent,
                promptText = promptText,
                attachedImage = attachedImage,
                attachedFileName = attachedFileName,
                attachedFileContent = attachedFileContent,
                onChunk = { accumulated ->
                    if (accumulated.isNotEmpty()) {
                        _generationState.value = GenerationUiState.Streaming(accumulated)
                    }
                }
            )

            if (finalReply.isNotBlank()) {
                repository.saveMessage(
                    ChatMessageEntity(
                        sessionId = sessionId,
                        role = "model",
                        content = finalReply.trim()
                    )
                )
                _generationState.value = GenerationUiState.Idle
            } else {
                _generationState.value = GenerationUiState.Error(
                    "Zero Index Engine boş bir yanıt döndürdü. Lütfen tekrar deneyin."
                )
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Zero Index Engine timed out after failover", e)
            _generationState.value = GenerationUiState.Error(
                "Zero Index Engine yanıt süresi doldu. Bağlantınızı kontrol edip tekrar deneyin."
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Zero Index Engine streaming failed", e)
            _generationState.value = GenerationUiState.Error(
                formatZeroIndexErrorMessage(e)
            )
        }
    }

    private fun formatZeroIndexErrorMessage(e: Exception): String {
        val raw = e.message.orEmpty().lowercase()
        val isQuotaOrBusy = e is QuotaExceededException ||
            "429" in raw ||
            "quota" in raw ||
            "resource exhausted" in raw ||
            "resource_exhausted" in raw ||
            "too many requests" in raw ||
            "rate limit" in raw ||
            "503" in raw ||
            "overloaded" in raw ||
            "high demand" in raw ||
            "unavailable" in raw

        return when {
            isQuotaOrBusy ->
                "Zero Index Engine şu an yoğun veya kullanım limitine ulaşıldı. Lütfen kısa süre bekleyip tekrar deneyin."

            e is RequestTimeoutException || "deadline exceeded" in raw || "504" in raw ->
                "Zero Index Engine yanıt süresi doldu. Bağlantınızı kontrol edip tekrar deneyin."

            e is IOException || "unable to resolve host" in raw || "failed to connect" in raw ->
                "İnternet bağlantısı kurulamadı. Bağlantınızı kontrol edip tekrar deneyin."

            "app check" in raw || "403" in raw ->
                "Zero Index Engine güvenlik doğrulaması başarısız oldu (403). Lütfen uygulamayı yeniden başlatıp tekrar deneyin."

            e is ServerException ->
                "Zero Index Engine geçici bir sunucu hatasıyla karşılaştı. Lütfen tekrar deneyin."

            else ->
                "Zero Index Engine ile bağlantı kurulurken bir hata oluştu. Lütfen tekrar deneyin."
        }
    }
}
