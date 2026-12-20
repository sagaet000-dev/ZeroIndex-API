package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ai.ApiEndpointTestResult
import com.example.data.local.ApiKeyEntity
import com.example.ui.components.AtmosphereVariant
import com.example.ui.components.CodeBlockCard
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.GlassPillSurface
import com.example.ui.components.SolarGlassBackground
import com.example.ui.theme.CobaltSkyHighlight
import com.example.ui.theme.CyberError
import com.example.ui.theme.FrostedGlassBorder
import com.example.ui.theme.FrostedGlassBorderSubtle
import com.example.ui.theme.FrostedGlassFill
import com.example.ui.theme.FrostedGlassFillStrong
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SignalMint
import com.example.ui.theme.SmokedGlassFill
import com.example.ui.theme.SolarOrangeBright
import com.example.ui.theme.SolarOrangeCore
import com.example.ui.viewmodel.DeveloperApiViewModel
import com.example.ui.viewmodel.ZERO_INDEX_API_MODEL_OPTIONS
import kotlinx.coroutines.launch

private enum class IntegrationSnippetTab(val id: String, val label: String, val langHint: String) {
    WEB_JS("web_js", "Web / JS", "javascript"),
    PYTHON("python", "Python", "python"),
    KOTLIN("kotlin", "Android / Kotlin", "kotlin"),
    CURL("curl", "cURL", "bash")
}

@Composable
fun DeveloperApiScreen(
    viewModel: DeveloperApiViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val savedKeys by viewModel.savedKeys.collectAsStateWithLifecycle()
    val serverUrlInput by viewModel.serverUrlInput.collectAsStateWithLifecycle()
    val keyLabelInput by viewModel.keyLabelInput.collectAsStateWithLifecycle()
    val selectedModelId by viewModel.selectedModelId.collectAsStateWithLifecycle()
    val selectedKeyIdForDocs by viewModel.selectedKeyIdForDocs.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val healthStatus by viewModel.healthStatus.collectAsStateWithLifecycle()
    val liveTestResult by viewModel.liveTestResult.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val clipboardManager = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val revealedKeyIds = remember { mutableStateMapOf<Long, Boolean>() }
    var selectedTab by remember { mutableStateOf(IntegrationSnippetTab.WEB_JS) }

    LaunchedEffect(statusBanner) {
        statusBanner?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusBanner()
        }
    }

    val activeKeyForDocs = remember(savedKeys, selectedKeyIdForDocs) {
        savedKeys.firstOrNull { it.id == selectedKeyIdForDocs } ?: savedKeys.firstOrNull()
    }
    val docsBaseUrl = remember(serverUrlInput, activeKeyForDocs) {
        val raw = serverUrlInput.trim().ifBlank { activeKeyForDocs?.endpointUrl.orEmpty().trim() }
        val normalized = when {
            raw.isEmpty() -> "https://zero-index-api.vercel.app"
            raw.startsWith("http://") || raw.startsWith("https://") -> raw.trimEnd('/')
            else -> "https://${raw.trimEnd('/')}"
        }
        normalized
    }
    val docsApiKey = activeKeyForDocs?.apiKey ?: "zi_live_ANAHTARIN"
    val docsModelId = activeKeyForDocs?.modelId ?: selectedModelId

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedBorderColor = SolarOrangeBright,
        unfocusedBorderColor = FrostedGlassBorder,
        cursorColor = SolarOrangeBright,
        focusedLabelColor = SolarOrangeBright,
        unfocusedLabelColor = Color.White.copy(alpha = 0.68f),
        focusedPlaceholderColor = Color.White.copy(alpha = 0.45f),
        unfocusedPlaceholderColor = Color.White.copy(alpha = 0.45f),
        focusedContainerColor = Color.Black.copy(alpha = 0.25f),
        unfocusedContainerColor = Color.Black.copy(alpha = 0.18f)
    )

    SolarGlassBackground(
        variant = AtmosphereVariant.SETTINGS,
        modifier = modifier.testTag("developer_api_screen")
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    GlassCircleButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("developer_api_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Text(
                        text = stringResource(R.string.api_portal_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )

                    Spacer(modifier = Modifier.size(48.dp))
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .navigationBarsPadding(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Hero intro card
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = SmokedGlassFill,
                        border = BorderStroke(1.dp, FrostedGlassBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.Key,
                                    contentDescription = null,
                                    tint = SolarOrangeBright,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = stringResource(R.string.api_portal_hero_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = stringResource(R.string.api_portal_hero_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.80f)
                            )
                            GlassPillSurface(
                                fillColor = FrostedGlassFill,
                                borderColor = CobaltSkyHighlight.copy(alpha = 0.50f)
                            ) {
                                Text(
                                    text = "OpenAI-Uyumlu • POST /v1/chat/completions",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    color = CobaltSkyHighlight,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    // Card 1: API Server Connection
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = SmokedGlassFill,
                        border = BorderStroke(1.dp, FrostedGlassBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.Public,
                                    contentDescription = null,
                                    tint = CobaltSkyHighlight,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.api_portal_server_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                            }
                            Text(
                                text = stringResource(R.string.api_portal_server_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.74f)
                            )
                            OutlinedTextField(
                                value = serverUrlInput,
                                onValueChange = { viewModel.onServerUrlChanged(it) },
                                singleLine = true,
                                label = { Text(stringResource(R.string.api_portal_server_label)) },
                                placeholder = { Text("https://zero-index-api.vercel.app") },
                                colors = fieldColors,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("api_server_url_input")
                            )

                            GlassPillSurface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(enabled = !isBusy) { viewModel.saveAndCheckServer() }
                                    .testTag("check_api_server_button"),
                                fillColor = FrostedGlassFillStrong,
                                borderColor = CobaltSkyHighlight.copy(alpha = 0.65f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 13.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (isBusy) {
                                        CircularProgressIndicator(
                                            color = Color.White,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Outlined.CloudDone,
                                            contentDescription = null,
                                            tint = CobaltSkyHighlight,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.api_portal_save_check),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White
                                    )
                                }
                            }

                            healthStatus?.let { result ->
                                StatusResultPill(result = result)
                            }
                        }
                    }

                    // Card 2: Generate New API Key
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = SmokedGlassFill,
                        border = BorderStroke(1.dp, FrostedGlassBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.api_portal_create_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            OutlinedTextField(
                                value = keyLabelInput,
                                onValueChange = { viewModel.onKeyLabelChanged(it) },
                                singleLine = true,
                                label = { Text(stringResource(R.string.api_portal_key_label)) },
                                placeholder = { Text("Örn. Web Sitem, Discord Bot, Mobil Uygulama") },
                                colors = fieldColors,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("api_key_label_input")
                            )

                            Text(
                                text = stringResource(R.string.api_portal_default_model),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.78f)
                            )

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(vertical = 2.dp)
                            ) {
                                items(ZERO_INDEX_API_MODEL_OPTIONS, key = { it.id }) { option ->
                                    val isSelected = option.id == selectedModelId
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { viewModel.selectModel(option.id) }
                                            .testTag("api_model_chip_${option.id}"),
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (isSelected) SolarOrangeCore.copy(alpha = 0.32f) else FrostedGlassFill,
                                        border = BorderStroke(
                                            width = if (isSelected) 1.4.dp else 1.dp,
                                            color = if (isSelected) SolarOrangeBright else FrostedGlassBorderSubtle
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                        ) {
                                            Text(
                                                text = option.title,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color.White
                                            )
                                            Text(
                                                text = option.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color.White.copy(alpha = 0.72f)
                                            )
                                        }
                                    }
                                }
                            }

                            GlassPillSurface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(enabled = !isBusy) { viewModel.createApiKey() }
                                    .testTag("create_api_key_button"),
                                fillColor = SolarOrangeCore.copy(alpha = 0.72f),
                                borderColor = SolarOrangeBright
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 14.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.api_portal_create_button),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }

                    // Card 3: Saved API Keys
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = SmokedGlassFill,
                        border = BorderStroke(1.dp, FrostedGlassBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "${stringResource(R.string.api_portal_keys_title)} (${savedKeys.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )

                            if (savedKeys.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.api_portal_keys_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.68f)
                                )
                            } else {
                                savedKeys.forEach { keyEntity ->
                                    val isRevealed = revealedKeyIds[keyEntity.id] == true
                                    val isSelectedForDocs = activeKeyForDocs?.id == keyEntity.id
                                    ApiKeyItemCard(
                                        keyEntity = keyEntity,
                                        isRevealed = isRevealed,
                                        isSelectedForDocs = isSelectedForDocs,
                                        isBusy = isBusy,
                                        onSelectForDocs = { viewModel.selectKeyForDocs(keyEntity.id) },
                                        onToggleReveal = {
                                            revealedKeyIds[keyEntity.id] = !isRevealed
                                        },
                                        onCopy = {
                                            clipboardManager.setText(AnnotatedString(keyEntity.apiKey))
                                            scope.launch {
                                                snackbarHostState.showSnackbar("API anahtarı kopyalandı!")
                                            }
                                        },
                                        onLiveTest = { viewModel.runLiveApiTest(keyEntity) },
                                        onDelete = { viewModel.deleteKey(keyEntity.id) }
                                    )
                                }
                            }

                            liveTestResult?.let { result ->
                                StatusResultPill(result = result, title = "Canlı API Test Yanıtı")
                            }
                        }
                    }

                    // Card 4: Web & App Ready Integration Code
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = SmokedGlassFill,
                        border = BorderStroke(1.dp, FrostedGlassBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.Code,
                                    contentDescription = null,
                                    tint = SolarOrangeBright,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.api_portal_docs_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                            }
                            Text(
                                text = stringResource(R.string.api_portal_docs_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.76f)
                            )

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(IntegrationSnippetTab.entries, key = { it.id }) { tab ->
                                    val selected = tab == selectedTab
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable { selectedTab = tab }
                                            .testTag("snippet_tab_${tab.id}"),
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (selected) FrostedGlassFillStrong else FrostedGlassFill,
                                        border = BorderStroke(
                                            width = if (selected) 1.3.dp else 1.dp,
                                            color = if (selected) Color.White.copy(alpha = 0.8f) else FrostedGlassBorderSubtle
                                        )
                                    ) {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                                        )
                                    }
                                }
                            }

                            val snippetCode = remember(selectedTab, docsBaseUrl, docsApiKey, docsModelId) {
                                buildIntegrationSnippet(
                                    tab = selectedTab,
                                    baseUrl = docsBaseUrl,
                                    apiKey = docsApiKey,
                                    modelId = docsModelId
                                )
                            }

                            CodeBlockCard(
                                code = snippetCode,
                                languageHint = selectedTab.langHint
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun ApiKeyItemCard(
    keyEntity: ApiKeyEntity,
    isRevealed: Boolean,
    isSelectedForDocs: Boolean,
    isBusy: Boolean,
    onSelectForDocs: () -> Unit,
    onToggleReveal: () -> Unit,
    onCopy: () -> Unit,
    onLiveTest: () -> Unit,
    onDelete: () -> Unit
) {
    val displayedKey = remember(keyEntity.apiKey, isRevealed) {
        if (isRevealed) {
            keyEntity.apiKey
        } else {
            maskApiKey(keyEntity.apiKey)
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onSelectForDocs)
            .testTag("api_key_card_${keyEntity.id}"),
        shape = RoundedCornerShape(18.dp),
        color = if (isSelectedForDocs) FrostedGlassFill else Color.Black.copy(alpha = 0.28f),
        border = BorderStroke(
            width = if (isSelectedForDocs) 1.4.dp else 1.dp,
            color = if (isSelectedForDocs) SolarOrangeBright.copy(alpha = 0.8f) else FrostedGlassBorderSubtle
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = keyEntity.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (keyEntity.serverIssued) {
                        SignalMint.copy(alpha = 0.20f)
                    } else {
                        SolarOrangeCore.copy(alpha = 0.24f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (keyEntity.serverIssued) SignalMint else SolarOrangeBright
                    )
                ) {
                    Text(
                        text = if (keyEntity.serverIssued) "Sunucu Onaylı" else "Yerel Anahtar",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (keyEntity.serverIssued) SignalMint else SolarOrangeBright,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = displayedKey,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 12.sp,
                color = CobaltSkyHighlight,
                maxLines = if (isRevealed) 3 else 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 8.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = keyEntity.modelId,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                    if (isSelectedForDocs) {
                        Text(
                            text = "• Kodda Aktif",
                            style = MaterialTheme.typography.labelSmall,
                            color = SolarOrangeBright
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleReveal,
                        modifier = Modifier.testTag("toggle_key_visibility_${keyEntity.id}")
                    ) {
                        Icon(
                            imageVector = if (isRevealed) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = if (isRevealed) "Anahtarı gizle" else "Anahtarı göster",
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier.testTag("copy_api_key_button_${keyEntity.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = "API anahtarını kopyala",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onLiveTest,
                        enabled = !isBusy,
                        modifier = Modifier.testTag("test_api_key_button_${keyEntity.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PlayArrow,
                            contentDescription = "Anahtarla canlı API testi yap",
                            tint = SignalMint,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_api_key_button_${keyEntity.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "API anahtarını sil",
                            tint = CyberError,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusResultPill(
    result: ApiEndpointTestResult,
    title: String? = null
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (result.success) SignalMint.copy(alpha = 0.14f) else CyberError.copy(alpha = 0.18f),
        border = BorderStroke(
            1.dp,
            if (result.success) SignalMint.copy(alpha = 0.65f) else CyberError.copy(alpha = 0.7f)
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = if (result.success) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                contentDescription = null,
                tint = if (result.success) SignalMint else CyberError,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (title != null) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(
                    text = result.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.90f)
                )
            }
        }
    }
}

private fun maskApiKey(key: String): String {
    if (key.length <= 16) return key
    return "${key.take(14)}••••••••${key.takeLast(6)}"
}

private fun buildIntegrationSnippet(
    tab: IntegrationSnippetTab,
    baseUrl: String,
    apiKey: String,
    modelId: String
): String {
    return when (tab) {
        IntegrationSnippetTab.WEB_JS -> """
            // Web sitenize veya Node.js uygulamanıza ekleyin
            const res = await fetch("$baseUrl/v1/chat/completions", {
              method: "POST",
              headers: {
                "Content-Type": "application/json",
                "Authorization": "Bearer $apiKey"
              },
              body: JSON.stringify({
                model: "$modelId",
                messages: [
                  { role: "user", content: "Merhaba Zero Index, kendini tanıt!" }
                ]
              })
            });

            const data = await res.json();
            console.log(data.choices[0].message.content);
        """.trimIndent()

        IntegrationSnippetTab.PYTHON -> """
            import requests

            response = requests.post(
                "$baseUrl/v1/chat/completions",
                headers={
                    "Authorization": "Bearer $apiKey",
                    "Content-Type": "application/json",
                },
                json={
                    "model": "$modelId",
                    "messages": [
                        {"role": "user", "content": "Python ile hızlı sıralama yaz."}
                    ],
                },
                timeout=30,
            )

            print(response.json()["choices"][0]["message"]["content"])
        """.trimIndent()

        IntegrationSnippetTab.KOTLIN -> """
            import java.net.HttpURLConnection
            import java.net.URL
            import org.json.JSONArray
            import org.json.JSONObject

            val url = URL("$baseUrl/v1/chat/completions")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Authorization", "Bearer $apiKey")
            }

            val body = JSONObject().apply {
                put("model", "$modelId")
                put("messages", JSONArray().put(
                    JSONObject().put("role", "user").put("content", "Merhaba Zero Index!")
                ))
            }

            conn.outputStream.use { it.write(body.toString().toByteArray()) }
            val reply = conn.inputStream.bufferedReader().readText()
            println(reply)
        """.trimIndent()

        IntegrationSnippetTab.CURL -> """
            curl $baseUrl/v1/chat/completions \
              -H "Content-Type: application/json" \
              -H "Authorization: Bearer $apiKey" \
              -d '{
                "model": "$modelId",
                "messages": [
                  { "role": "user", "content": "Seni kim geliştirdi?" }
                ]
              }'
        """.trimIndent()
    }
}
