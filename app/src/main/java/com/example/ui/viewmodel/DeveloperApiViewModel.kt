package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.ApiEndpointTestResult
import com.example.ai.ZeroIndexApiPortalClient
import com.example.data.local.ApiKeyEntity
import com.example.data.local.ZeroIndexDatabase
import com.example.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ZeroIndexModelOption(
    val id: String,
    val title: String,
    val subtitle: String
)

val ZERO_INDEX_API_MODEL_OPTIONS = listOf(
    ZeroIndexModelOption("zero-index-1", "zero-index-1", "Genel & Mantık"),
    ZeroIndexModelOption("zero-index-code", "zero-index-code", "Kodlama Uzmanı"),
    ZeroIndexModelOption("zero-index-study", "zero-index-study", "Ders & Ödev"),
    ZeroIndexModelOption("zero-index-creative", "zero-index-creative", "Yaratıcı Yazarlık")
)

class DeveloperApiViewModel(application: Application) : AndroidViewModel(application) {

    private val apiKeyDao = ZeroIndexDatabase.getInstance(application).apiKeyDao()
    private val preferences = UserPreferencesRepository(application)
    private val portalClient = ZeroIndexApiPortalClient()

    val savedKeys: StateFlow<List<ApiKeyEntity>> = apiKeyDao.observeAllKeys()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _serverUrlInput = MutableStateFlow("")
    val serverUrlInput: StateFlow<String> = _serverUrlInput.asStateFlow()

    private val _keyLabelInput = MutableStateFlow("")
    val keyLabelInput: StateFlow<String> = _keyLabelInput.asStateFlow()

    private val _selectedModelId = MutableStateFlow(ZERO_INDEX_API_MODEL_OPTIONS.first().id)
    val selectedModelId: StateFlow<String> = _selectedModelId.asStateFlow()

    private val _selectedKeyIdForDocs = MutableStateFlow<Long?>(null)
    val selectedKeyIdForDocs: StateFlow<Long?> = _selectedKeyIdForDocs.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _healthStatus = MutableStateFlow<ApiEndpointTestResult?>(null)
    val healthStatus: StateFlow<ApiEndpointTestResult?> = _healthStatus.asStateFlow()

    private val _liveTestResult = MutableStateFlow<ApiEndpointTestResult?>(null)
    val liveTestResult: StateFlow<ApiEndpointTestResult?> = _liveTestResult.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    init {
        viewModelScope.launch {
            _serverUrlInput.value = preferences.apiBaseUrl.first()
        }
    }

    fun onServerUrlChanged(value: String) {
        _serverUrlInput.value = value
        _healthStatus.value = null
    }

    fun onKeyLabelChanged(value: String) {
        _keyLabelInput.value = value
    }

    fun selectModel(modelId: String) {
        _selectedModelId.value = modelId
    }

    fun selectKeyForDocs(keyId: Long) {
        _selectedKeyIdForDocs.value = keyId
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun saveAndCheckServer() {
        val rawUrl = _serverUrlInput.value.trim()
        viewModelScope.launch {
            _isBusy.value = true
            val normalized = portalClient.normalizeBaseUrl(rawUrl).orEmpty()
            _serverUrlInput.value = normalized
            preferences.setApiBaseUrl(normalized)
            if (normalized.isEmpty()) {
                _healthStatus.value = null
                _statusBanner.value = "Sunucu adresi temizlendi. Anahtarlar yerel olarak üretilecek."
            } else {
                val result = portalClient.checkServerHealth(normalized)
                _healthStatus.value = result
            }
            _isBusy.value = false
        }
    }

    fun createApiKey() {
        if (_isBusy.value) return
        val label = _keyLabelInput.value.trim().ifBlank { "Zero Index Projesi" }
        val modelId = _selectedModelId.value
        val normalizedUrl = portalClient.normalizeBaseUrl(_serverUrlInput.value).orEmpty()

        viewModelScope.launch {
            _isBusy.value = true
            if (normalizedUrl.isNotEmpty()) {
                preferences.setApiBaseUrl(normalizedUrl)
                val remoteResult = portalClient.issueKeyOnServer(normalizedUrl, label, modelId)
                remoteResult.fold(
                    onSuccess = { issued ->
                        val newId = apiKeyDao.insertKey(
                            ApiKeyEntity(
                                label = label,
                                apiKey = issued.apiKey,
                                modelId = modelId,
                                serverIssued = true,
                                endpointUrl = normalizedUrl
                            )
                        )
                        _selectedKeyIdForDocs.value = newId
                        _keyLabelInput.value = ""
                        _statusBanner.value = "Sunucu onaylı Zero Index API anahtarı oluşturuldu — web sitende hemen kullanabilirsin!"
                    },
                    onFailure = { err ->
                        val localKey = portalClient.generateLocalSecureKey()
                        val newId = apiKeyDao.insertKey(
                            ApiKeyEntity(
                                label = label,
                                apiKey = localKey,
                                modelId = modelId,
                                serverIssued = false,
                                endpointUrl = normalizedUrl
                            )
                        )
                        _selectedKeyIdForDocs.value = newId
                        _keyLabelInput.value = ""
                        _statusBanner.value = "Sunucuya ulaşılamadığı için yerel anahtar üretildi (${err.localizedMessage ?: "bağlantı yok"}). Bunu sunucundaki ZERO_INDEX_API_KEYS değerine ekleyebilirsin."
                    }
                )
            } else {
                val localKey = portalClient.generateLocalSecureKey()
                val newId = apiKeyDao.insertKey(
                    ApiKeyEntity(
                        label = label,
                        apiKey = localKey,
                        modelId = modelId,
                        serverIssued = false,
                        endpointUrl = ""
                    )
                )
                _selectedKeyIdForDocs.value = newId
                _keyLabelInput.value = ""
                _statusBanner.value = "Zero Index API anahtarı oluşturuldu. Kendi sunucuna (ZERO_INDEX_API_KEYS) ekleyip hemen bağlayabilirsin."
            }
            _isBusy.value = false
        }
    }

    fun deleteKey(keyId: Long) {
        viewModelScope.launch {
            apiKeyDao.deleteKeyById(keyId)
            if (_selectedKeyIdForDocs.value == keyId) {
                _selectedKeyIdForDocs.value = null
            }
            _statusBanner.value = "API anahtarı listeden silindi."
        }
    }

    fun runLiveApiTest(keyEntity: ApiKeyEntity) {
        val targetUrl = portalClient.normalizeBaseUrl(
            _serverUrlInput.value.ifBlank { keyEntity.endpointUrl }
        )
        if (targetUrl.isNullOrBlank()) {
            _liveTestResult.value = ApiEndpointTestResult(
                false,
                "Canlı test için yukarıya dağıtılmış Zero Index API sunucu adresini (ör. https://zero-index-api.vercel.app) gir."
            )
            return
        }

        viewModelScope.launch {
            _isBusy.value = true
            _liveTestResult.value = null
            val result = portalClient.sendLiveTestRequest(
                rawBaseUrl = targetUrl,
                apiKey = keyEntity.apiKey,
                modelId = keyEntity.modelId,
                prompt = "Kısaca kendini tanıt."
            )
            _liveTestResult.value = result
            _isBusy.value = false
        }
    }
}
