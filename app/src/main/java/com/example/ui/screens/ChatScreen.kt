package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ai.AssistantMode
import com.example.ui.components.AtmosphereVariant
import com.example.ui.components.ChatInputBar
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.GlassPillSurface
import com.example.ui.components.MessageBubble
import com.example.ui.components.SolarGlassBackground
import com.example.ui.components.StreamingMessageCard
import com.example.ui.theme.DeepObsidianSurface
import com.example.ui.theme.FrostedGlassBorder
import com.example.ui.theme.FrostedGlassFill
import com.example.ui.theme.FrostedGlassFillStrong
import com.example.ui.viewmodel.GenerationUiState
import com.example.ui.viewmodel.ZeroIndexViewModel
import com.example.util.VoiceController
import kotlinx.coroutines.launch

private data class WelcomeQuickPill(
    val emoji: String,
    val label: String,
    val prompt: String
)

@Composable
fun ChatScreen(
    viewModel: ZeroIndexViewModel,
    onOpenSettingsAbout: () -> Unit,
    onOpenDeveloperApi: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()

    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val activeSessionId by viewModel.activeSessionId.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val selectedMode by viewModel.selectedMode.collectAsStateWithLifecycle()
    val inputText by viewModel.inputText.collectAsStateWithLifecycle()
    val pendingAttachment by viewModel.pendingAttachment.collectAsStateWithLifecycle()
    val generationState by viewModel.generationState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    var showVoiceScreen by remember { mutableStateOf(false) }
    var voiceTranscript by remember { mutableStateOf("") }
    var showChatMoreMenu by remember { mutableStateOf(false) }

    val voiceController = remember(context) {
        VoiceController(
            context = context,
            onSpeechResult = { spoken ->
                voiceTranscript = spoken
                showVoiceScreen = false
                viewModel.sendMessage(explicitPrompt = spoken)
            },
            onSpeechError = { err ->
                viewModel.showTransientMessage(err)
            }
        )
    }

    DisposableEffect(voiceController) {
        onDispose { voiceController.release() }
    }

    val isListening by voiceController.isListening.collectAsStateWithLifecycle()
    val speakingMessageId by voiceController.speakingMessageId.collectAsStateWithLifecycle()

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.attachImageUri(uri)
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.attachTextFileUri(uri)
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceController.startListening()
        } else {
            viewModel.showTransientMessage(context.getString(R.string.chat_mic_permission_denied))
        }
    }

    val triggerMic = {
        if (isListening) {
            voiceController.stopListening()
        } else {
            val hasMicPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasMicPermission) {
                voiceController.startListening()
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearTransientMessage()
        }
    }

    LaunchedEffect(messages.size, generationState) {
        val totalItems = messages.size +
            if (generationState is GenerationUiState.Loading ||
                generationState is GenerationUiState.Streaming ||
                generationState is GenerationUiState.Error
            ) 1 else 0
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    // Dedicated full-screen Voice Assistant Orb Screen (Exact Reference Center Screen)
    if (showVoiceScreen) {
        VoiceAssistantScreen(
            selectedMode = selectedMode,
            isListening = isListening,
            transcriptText = voiceTranscript,
            onToggleMic = triggerMic,
            onCycleMode = {
                val modes = AssistantMode.entries
                val nextIndex = (modes.indexOf(selectedMode) + 1) % modes.size
                viewModel.selectMode(modes[nextIndex])
            },
            onOpenSettingsAbout = {
                voiceController.stopListening()
                showVoiceScreen = false
                onOpenSettingsAbout()
            },
            onClose = {
                voiceController.stopListening()
                showVoiceScreen = false
            }
        )
        return
    }

    val isWelcomeState = messages.isEmpty() && generationState is GenerationUiState.Idle
    val isGenerating = generationState is GenerationUiState.Loading ||
        generationState is GenerationUiState.Streaming

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            HistoryDrawerContent(
                sessions = sessions,
                activeSessionId = activeSessionId,
                onNewChat = {
                    voiceController.stopSpeaking()
                    viewModel.startNewChat()
                    scope.launch { drawerState.close() }
                },
                onSelectSession = { sessionId ->
                    voiceController.stopSpeaking()
                    viewModel.selectSession(sessionId)
                    scope.launch { drawerState.close() }
                },
                onRenameSession = { id, newTitle ->
                    viewModel.renameSession(id, newTitle)
                },
                onDeleteSession = { id ->
                    viewModel.deleteSession(id)
                },
                onOpenDeveloperApi = {
                    scope.launch { drawerState.close() }
                    onOpenDeveloperApi()
                },
                onOpenSettingsAbout = {
                    scope.launch { drawerState.close() }
                    onOpenSettingsAbout()
                }
            )
        }
    ) {
        SolarGlassBackground(
            variant = if (isWelcomeState) AtmosphereVariant.WELCOME else AtmosphereVariant.CHAT,
            modifier = modifier.testTag("chat_screen")
        ) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    if (isWelcomeState) {
                        // Reference Left Screen Top Bar: circular avatar/history button left + frosted pill right
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable { scope.launch { drawerState.open() } }
                                    .testTag("open_history_drawer_button"),
                                shape = CircleShape,
                                color = Color.Black,
                                border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.65f))
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_zero_index_orb_1797702381119),
                                    contentDescription = stringResource(R.string.drawer_open_menu),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            GlassPillSurface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(onClick = onOpenSettingsAbout)
                                    .testTag("top_settings_button"),
                                fillColor = Color.White.copy(alpha = 0.14f),
                                borderColor = Color.White.copy(alpha = 0.32f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.AutoAwesome,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.app_name),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    } else {
                        // Reference Right Screen Top Bar: circular Back button left + centered title + circular ••• menu right
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            GlassCircleButton(
                                onClick = {
                                    voiceController.stopSpeaking()
                                    viewModel.startNewChat()
                                },
                                modifier = Modifier.testTag("top_new_chat_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.action_back),
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Text(
                                text = "Nasıl Yardımcı Olabilirim?",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )

                            Box {
                                GlassCircleButton(
                                    onClick = { showChatMoreMenu = true },
                                    modifier = Modifier.testTag("open_history_drawer_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreHoriz,
                                        contentDescription = stringResource(R.string.drawer_open_menu),
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                DropdownMenu(
                                    expanded = showChatMoreMenu,
                                    onDismissRequest = { showChatMoreMenu = false },
                                    containerColor = DeepObsidianSurface.copy(alpha = 0.96f),
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(1.dp, FrostedGlassBorder)
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.drawer_title), color = Color.White) },
                                        leadingIcon = {
                                            Icon(Icons.Outlined.History, contentDescription = null, tint = Color.White)
                                        },
                                        onClick = {
                                            showChatMoreMenu = false
                                            scope.launch { drawerState.open() }
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.chat_new_session), color = Color.White) },
                                        leadingIcon = {
                                            Icon(Icons.Outlined.AddComment, contentDescription = null, tint = Color.White)
                                        },
                                        onClick = {
                                            showChatMoreMenu = false
                                            voiceController.stopSpeaking()
                                            viewModel.startNewChat()
                                        }
                                    )
                                    HorizontalDivider(color = FrostedGlassBorder.copy(alpha = 0.25f))
                                    AssistantMode.entries.forEach { mode ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = stringResource(mode.labelRes),
                                                    color = if (mode == selectedMode) Color.White else Color.White.copy(alpha = 0.72f),
                                                    fontWeight = if (mode == selectedMode) FontWeight.SemiBold else FontWeight.Normal
                                                )
                                            },
                                            trailingIcon = if (mode == selectedMode) {
                                                {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Check,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            } else null,
                                            onClick = {
                                                showChatMoreMenu = false
                                                viewModel.selectMode(mode)
                                            }
                                        )
                                    }
                                    HorizontalDivider(color = FrostedGlassBorder.copy(alpha = 0.25f))
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.api_portal_title), color = Color.White) },
                                        leadingIcon = {
                                            Icon(Icons.Outlined.Key, contentDescription = null, tint = Color.White)
                                        },
                                        onClick = {
                                            showChatMoreMenu = false
                                            onOpenDeveloperApi()
                                        },
                                        modifier = Modifier.testTag("chat_menu_developer_api_button")
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.drawer_settings_about), color = Color.White) },
                                        leadingIcon = {
                                            Icon(Icons.Outlined.Settings, contentDescription = null, tint = Color.White)
                                        },
                                        onClick = {
                                            showChatMoreMenu = false
                                            onOpenSettingsAbout()
                                        },
                                        modifier = Modifier.testTag("top_settings_button")
                                    )
                                }
                            }
                        }
                    }
                },
                bottomBar = {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        ChatInputBar(
                            modifier = Modifier.widthIn(max = 840.dp),
                            inputText = inputText,
                            onInputChange = { viewModel.onInputTextChanged(it) },
                            pendingAttachment = pendingAttachment,
                            onRemoveAttachment = { viewModel.removePendingAttachment() },
                            onPickPhoto = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onPickFile = {
                                filePickerLauncher.launch(
                                    arrayOf(
                                        "text/*",
                                        "application/json",
                                        "application/xml",
                                        "application/javascript",
                                        "*/*"
                                    )
                                )
                            },
                            onOpenVoiceAssistant = {
                                voiceTranscript = ""
                                showVoiceScreen = true
                            },
                            isGenerating = isGenerating,
                            onSend = {
                                voiceController.stopListening()
                                viewModel.sendMessage()
                            },
                            onStopGeneration = { viewModel.stopGeneration() }
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    if (isWelcomeState) {
                        WelcomeReferenceLayout(
                            selectedMode = selectedMode,
                            onSelectMode = { viewModel.selectMode(it) },
                            onQuickPromptClick = { prompt -> viewModel.sendMessage(explicitPrompt = prompt) },
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxSize()
                        )
                    } else {
                        val lastModelIndex = messages.indexOfLast { it.role == "model" }
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .widthIn(max = 840.dp)
                                .fillMaxSize()
                                .testTag("chat_messages_list"),
                            contentPadding = PaddingValues(top = 6.dp, bottom = 18.dp)
                        ) {
                            itemsIndexed(messages, key = { _, msg -> msg.id }) { index, msg ->
                                MessageBubble(
                                    message = msg,
                                    isLatestModelMessage = index == lastModelIndex && !isGenerating,
                                    isSpeaking = speakingMessageId == msg.id,
                                    onRegenerate = {
                                        voiceController.stopSpeaking()
                                        viewModel.regenerateLastResponse()
                                    },
                                    onToggleSpeak = {
                                        val started = voiceController.toggleSpeak(msg.id, msg.content)
                                        if (!started) {
                                            viewModel.showTransientMessage(
                                                context.getString(R.string.chat_tts_unavailable)
                                            )
                                        }
                                    }
                                )
                            }

                            when (val state = generationState) {
                                is GenerationUiState.Loading -> {
                                    item(key = "streaming_loading") {
                                        StreamingMessageCard(partialText = null)
                                    }
                                }

                                is GenerationUiState.Streaming -> {
                                    item(key = "streaming_active") {
                                        StreamingMessageCard(partialText = state.partialText)
                                    }
                                }

                                is GenerationUiState.Error -> {
                                    item(key = "generation_error") {
                                        ErrorMessageBanner(
                                            message = state.message,
                                            onRetry = { viewModel.regenerateLastResponse() }
                                        )
                                    }
                                }

                                GenerationUiState.Idle -> Unit
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Exact visual match to Reference Left Screen:
 * Bold centered atmospheric greeting ("Welcome... How May I Assist You Today?")
 * + generous clean glowing negative space
 * + 2 staggered horizontal rows of frosted glass pills floating directly above the pill composer!
 */
@Composable
private fun WelcomeReferenceLayout(
    selectedMode: AssistantMode,
    onSelectMode: (AssistantMode) -> Unit,
    onQuickPromptClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val quickPills = remember(selectedMode) {
        when (selectedMode) {
            AssistantMode.GENERAL -> listOf(
                WelcomeQuickPill("💡", "Fikir Üret", selectedMode.starterPrompts[2]),
                WelcomeQuickPill("🧠", "Akıllı Öğren", selectedMode.starterPrompts[0]),
                WelcomeQuickPill("🎯", "Plan Hazırla", selectedMode.starterPrompts[1]),
                WelcomeQuickPill("🌐", "Çeviri & Özet", "İngilizce bir metni doğal Türkçe'ye çevir ve ana fikrini özetle.")
            )

            AssistantMode.CODING -> listOf(
                WelcomeQuickPill("🐍", "Python Kodu", selectedMode.starterPrompts[0]),
                WelcomeQuickPill("⚡", "Kotlin UI", selectedMode.starterPrompts[1]),
                WelcomeQuickPill("🎨", "HTML & CSS", selectedMode.starterPrompts[2]),
                WelcomeQuickPill("🐞", "Hata Ayıkla", "Kodumdaki hatayı bulmak ve optimize etmek için nasıl paylaşmalıyım?")
            )

            AssistantMode.STUDY -> listOf(
                WelcomeQuickPill("📐", "Matematik", selectedMode.starterPrompts[0]),
                WelcomeQuickPill("🧬", "Fen Bilimleri", selectedMode.starterPrompts[1]),
                WelcomeQuickPill("🇬🇧", "İngilizce", selectedMode.starterPrompts[2]),
                WelcomeQuickPill("📝", "Sınav Özeti", "7. sınıf fen bilimleri için kısa tekrar notları ve 5 test sorusu hazırla.")
            )

            AssistantMode.CREATIVE -> listOf(
                WelcomeQuickPill("🚀", "Bilim Kurgu", selectedMode.starterPrompts[0]),
                WelcomeQuickPill("✨", "Slogan Üret", selectedMode.starterPrompts[1]),
                WelcomeQuickPill("📖", "Günlük Yaz", selectedMode.starterPrompts[2]),
                WelcomeQuickPill("🎬", "Senaryo", "Kısa bir YouTube teknoloji videosu için dikkat çekici giriş senaryosu yaz.")
            )
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(34.dp))

        // Large editorial centered greeting matching "Welcome, Noah 👋 / How May I Assist / You Today?"
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) {
                    append("Merhaba! \uD83D\uDC4B\n")
                }
                withStyle(SpanStyle(color = Color.White.copy(alpha = 0.80f), fontWeight = FontWeight.SemiBold)) {
                    append("Bugün Sana Nasıl\n")
                }
                withStyle(SpanStyle(color = Color.White.copy(alpha = 0.62f), fontWeight = FontWeight.SemiBold)) {
                    append("Yardımcı Olabilirim?")
                }
            },
            style = MaterialTheme.typography.displaySmall.copy(
                fontSize = 31.sp,
                lineHeight = 39.sp
            ),
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        )

        // Open glowing negative space just like the reference hero canvas
        Spacer(modifier = Modifier.weight(1f))

        // Row 1: Staggered frosted glass Mode Pills
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(AssistantMode.entries, key = { it.name }) { mode ->
                val selected = mode == selectedMode
                val emoji = when (mode) {
                    AssistantMode.GENERAL -> "✨"
                    AssistantMode.CODING -> "💻"
                    AssistantMode.STUDY -> "📚"
                    AssistantMode.CREATIVE -> "✍️"
                }
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onSelectMode(mode) }
                        .testTag("mode_chip_${mode.name.lowercase()}"),
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) FrostedGlassFillStrong else FrostedGlassFill,
                    border = BorderStroke(
                        width = if (selected) 1.4.dp else 1.dp,
                        color = if (selected) Color.White.copy(alpha = 0.78f) else FrostedGlassBorder
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = emoji, fontSize = 15.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(mode.labelRes),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Row 2: Staggered frosted glass Quick Action Prompt Pills (identical 2-row rhythm to reference)
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(start = 28.dp, end = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(quickPills) { index, pill ->
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onQuickPromptClick(pill.prompt) }
                        .testTag("starter_prompt_$index"),
                    shape = RoundedCornerShape(999.dp),
                    color = FrostedGlassFill,
                    border = BorderStroke(1.dp, FrostedGlassBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = pill.emoji, fontSize = 15.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = pill.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.94f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun ErrorMessageBanner(
    message: String,
    onRetry: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("generation_error_banner"),
        shape = RoundedCornerShape(18.dp),
        color = Color(0x995A1525),
        border = BorderStroke(1.dp, Color(0xAAFF6B81))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = Color(0xFFFFE4E8),
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFFFE4E8),
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onRetry,
                modifier = Modifier.testTag("retry_generation_button")
            ) {
                Text(
                    text = stringResource(R.string.chat_retry),
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
