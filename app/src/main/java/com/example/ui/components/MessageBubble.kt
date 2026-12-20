package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ChatMessageEntity
import com.example.ui.theme.CobaltSkyHighlight
import com.example.ui.theme.FrostedGlassBorder
import com.example.ui.theme.FrostedGlassBorderSubtle
import com.example.ui.theme.FrostedGlassFill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SignalMint
import com.example.ui.theme.SmokedGlassFill
import kotlinx.coroutines.delay
import java.io.File

private sealed interface MessageSegment {
    data class TextSegment(val text: String) : MessageSegment
    data class CodeSegment(val language: String, val code: String) : MessageSegment
}

private val CODE_FENCE_REGEX = Regex("```([a-zA-Z0-9#+.-]*)\\s*\\n([\\s\\S]*?)```")

private fun parseMessageSegments(raw: String): List<MessageSegment> {
    val segments = mutableListOf<MessageSegment>()
    var lastIndex = 0
    CODE_FENCE_REGEX.findAll(raw).forEach { match ->
        val before = raw.substring(lastIndex, match.range.first)
        if (before.isNotBlank()) {
            segments.add(MessageSegment.TextSegment(before.trim()))
        }
        val lang = match.groupValues[1]
        val code = match.groupValues[2]
        segments.add(MessageSegment.CodeSegment(lang, code))
        lastIndex = match.range.last + 1
    }
    if (lastIndex < raw.length) {
        val remaining = raw.substring(lastIndex)
        if (remaining.isNotBlank()) {
            segments.add(MessageSegment.TextSegment(remaining.trim()))
        }
    }
    if (segments.isEmpty() && raw.isNotEmpty()) {
        segments.add(MessageSegment.TextSegment(raw))
    }
    return segments
}

@Composable
fun MessageBubble(
    message: ChatMessageEntity,
    isLatestModelMessage: Boolean,
    isSpeaking: Boolean,
    onRegenerate: () -> Unit,
    onToggleSpeak: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isUser = message.role == "user"
    val clipboardManager = LocalClipboardManager.current
    var copiedResponse by remember { mutableStateOf(false) }

    LaunchedEffect(copiedResponse) {
        if (copiedResponse) {
            delay(2_000)
            copiedResponse = false
        }
    }

    if (isUser) {
        // Exact match to right-aligned "You" frosted warm-glass bubble in reference Screen 3
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = "Sen",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.78f),
                modifier = Modifier.padding(end = 6.dp, bottom = 5.dp)
            )

            Surface(
                modifier = Modifier
                    .widthIn(max = 310.dp)
                    .testTag("user_message_bubble"),
                shape = RoundedCornerShape(
                    topStart = 20.dp,
                    topEnd = 4.dp,
                    bottomStart = 20.dp,
                    bottomEnd = 20.dp
                ),
                color = Color.White.copy(alpha = 0.13f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    if (message.attachmentType == "image" && !message.attachmentImageUri.isNullOrBlank()) {
                        val imageFile = remember(message.attachmentImageUri) {
                            File(message.attachmentImageUri)
                        }
                        if (imageFile.exists()) {
                            AsyncImage(
                                model = imageFile,
                                contentDescription = message.attachmentName ?: "Ekli görsel",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 120.dp, max = 210.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    } else if (message.attachmentType == "file" && !message.attachmentName.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color.Black.copy(alpha = 0.30f),
                            border = BorderStroke(1.dp, FrostedGlassBorderSubtle)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Description,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = message.attachmentName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    SelectionContainer {
                        Text(
                            text = message.content,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White
                        )
                    }
                }
            }
        }
    } else {
        // Exact match to left-aligned "NexoraAI" -> "Zero Index" smoked-glass bubble in reference Screen 3
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.88f),
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .testTag("assistant_message_bubble"),
                shape = RoundedCornerShape(
                    topStart = 4.dp,
                    topEnd = 20.dp,
                    bottomStart = 20.dp,
                    bottomEnd = 20.dp
                ),
                color = SmokedGlassFill,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    FormattedMarkdownContent(rawText = message.content)
                }
            }

            // Action row underneath: exact frosted "Yeniden Üret..." pill (matching "Generate...") + Copy & Speak
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (isLatestModelMessage) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onRegenerate)
                            .testTag("regenerate_response_button"),
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                    ) {
                        Text(
                            text = "Yeniden Üret…",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 13.dp)
                        )
                    }
                }

                IconButton(
                    onClick = {
                        clipboardManager.setText(AnnotatedString(message.content))
                        copiedResponse = true
                    },
                    modifier = Modifier.testTag("copy_response_button")
                ) {
                    Icon(
                        imageVector = if (copiedResponse) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
                        contentDescription = stringResource(R.string.chat_copy_response),
                        tint = if (copiedResponse) SignalMint else Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.size(19.dp)
                    )
                }

                IconButton(
                    onClick = onToggleSpeak,
                    modifier = Modifier.testTag("speak_response_button")
                ) {
                    Icon(
                        imageVector = if (isSpeaking) Icons.Rounded.StopCircle else Icons.AutoMirrored.Outlined.VolumeUp,
                        contentDescription = stringResource(
                            if (isSpeaking) R.string.chat_stop_speaking else R.string.chat_speak
                        ),
                        tint = if (isSpeaking) CobaltSkyHighlight else Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun StreamingMessageCard(
    partialText: String?,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "stream_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(650),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = Color.White.copy(alpha = 0.88f),
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
        )

        if (partialText.isNullOrBlank()) {
            // Matches the frosted "Generate..." pill while thinking
            Surface(
                modifier = Modifier.testTag("streaming_message_card"),
                shape = RoundedCornerShape(999.dp),
                color = FrostedGlassFill,
                border = BorderStroke(1.dp, FrostedGlassBorder)
            ) {
                Text(
                    text = "Üretiliyor…",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier
                        .alpha(pulseAlpha)
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                )
            }
        } else {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .testTag("streaming_message_card"),
                shape = RoundedCornerShape(
                    topStart = 4.dp,
                    topEnd = 20.dp,
                    bottomStart = 20.dp,
                    bottomEnd = 20.dp
                ),
                color = SmokedGlassFill,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.34f))
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    FormattedMarkdownContent(rawText = partialText)
                }
            }
        }
    }
}

@Composable
private fun FormattedMarkdownContent(rawText: String) {
    val segments = remember(rawText) { parseMessageSegments(rawText) }
    val inlineCodeBg = Color.White.copy(alpha = 0.12f)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        segments.forEach { segment ->
            when (segment) {
                is MessageSegment.CodeSegment -> {
                    CodeBlockCard(
                        code = segment.code,
                        languageHint = segment.language
                    )
                }

                is MessageSegment.TextSegment -> {
                    val annotated = remember(segment.text) {
                        formatRichMarkdownText(
                            text = segment.text,
                            accentColor = CobaltSkyHighlight,
                            inlineCodeBg = inlineCodeBg
                        )
                    }
                    SelectionContainer {
                        Text(
                            text = annotated,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White.copy(alpha = 0.94f)
                        )
                    }
                }
            }
        }
    }
}

private fun formatRichMarkdownText(
    text: String,
    accentColor: Color,
    inlineCodeBg: Color
): AnnotatedString {
    val lines = text.lines()
    return buildAnnotatedString {
        lines.forEachIndexed { lineIndex, originalLine ->
            val trimmed = originalLine.trimStart()
            val isHeading = trimmed.startsWith("### ") || trimmed.startsWith("## ") || trimmed.startsWith("# ")
            val isBullet = trimmed.startsWith("- ") || trimmed.startsWith("* ")

            val lineContent = when {
                trimmed.startsWith("### ") -> trimmed.removePrefix("### ")
                trimmed.startsWith("## ") -> trimmed.removePrefix("## ")
                trimmed.startsWith("# ") -> trimmed.removePrefix("# ")
                isBullet -> "•  ${trimmed.drop(2)}"
                else -> originalLine
            }

            val lineStart = length
            appendInlineMarkdown(
                source = lineContent,
                accentColor = accentColor,
                inlineCodeBg = inlineCodeBg
            )
            if (isHeading) {
                addStyle(
                    SpanStyle(fontWeight = FontWeight.Bold, color = Color.White),
                    lineStart,
                    length
                )
            }
            if (lineIndex < lines.lastIndex) {
                append("\n")
            }
        }
    }
}

private fun AnnotatedString.Builder.appendInlineMarkdown(
    source: String,
    accentColor: Color,
    inlineCodeBg: Color
) {
    val inlineRegex = Regex("(`[^`]+`|\\*\\*[^*]+\\*\\*|\\*[^*]+\\*)")
    var cursor = 0
    inlineRegex.findAll(source).forEach { match ->
        if (match.range.first > cursor) {
            append(source.substring(cursor, match.range.first))
        }
        val token = match.value
        val start = length
        when {
            token.startsWith("`") && token.endsWith("`") && token.length >= 2 -> {
                append(" ${token.substring(1, token.length - 1)} ")
                addStyle(
                    SpanStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        color = accentColor,
                        background = inlineCodeBg
                    ),
                    start,
                    length
                )
            }

            token.startsWith("**") && token.endsWith("**") && token.length >= 4 -> {
                append(token.substring(2, token.length - 2))
                addStyle(SpanStyle(fontWeight = FontWeight.Bold), start, length)
            }

            token.startsWith("*") && token.endsWith("*") && token.length >= 2 -> {
                append(token.substring(1, token.length - 1))
                addStyle(SpanStyle(fontStyle = FontStyle.Italic), start, length)
            }

            else -> append(token)
        }
        cursor = match.range.last + 1
    }
    if (cursor < source.length) {
        append(source.substring(cursor))
    }
}
