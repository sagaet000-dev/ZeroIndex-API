package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.AssistantMode
import com.example.ui.components.AtmosphereVariant
import com.example.ui.components.EclipseVoiceOrb
import com.example.ui.components.GlassCircleButton
import com.example.ui.components.GlassPillSurface
import com.example.ui.components.SolarGlassBackground
import com.example.ui.theme.FrostedGlassBorder
import com.example.ui.theme.FrostedGlassFill

@Composable
fun VoiceAssistantScreen(
    selectedMode: AssistantMode,
    isListening: Boolean,
    transcriptText: String,
    onToggleMic: () -> Unit,
    onCycleMode: () -> Unit,
    onOpenSettingsAbout: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onClose)

    SolarGlassBackground(
        variant = AtmosphereVariant.VOICE,
        modifier = modifier.testTag("voice_assistant_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar — identical to center reference screen: Back circle, centered title, ••• circle
            Row(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                GlassCircleButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("voice_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Text(
                    text = "Sesli Asistanın",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Medium
                )

                GlassCircleButton(
                    onClick = onOpenSettingsAbout,
                    modifier = Modifier.testTag("voice_more_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreHoriz,
                        contentDescription = stringResource(R.string.drawer_settings_about),
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Headline matching "Hi, 👋 I'm Your Voice / Assistant. How Can I / Help?"
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.SemiBold)) {
                        append("Merhaba, \uD83D\uDC4B Zero Index\n")
                    }
                    withStyle(SpanStyle(color = Color.White.copy(alpha = 0.62f), fontWeight = FontWeight.Medium)) {
                        append("Sesli Asistanın. Nasıl\nYardımcı Olabilirim?")
                    }
                },
                style = MaterialTheme.typography.headlineSmall.copy(
                    lineHeight = 32.sp,
                    fontSize = 24.sp
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Subtle active mode pill indicator
            GlassPillSurface(
                fillColor = FrostedGlassFill,
                borderColor = FrostedGlassBorder.copy(alpha = 0.35f)
            ) {
                Text(
                    text = stringResource(selectedMode.labelRes),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.88f),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            // Centerpiece 3D Solar-Cobalt Eclipse Orb
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                EclipseVoiceOrb(
                    isListening = isListening,
                    modifier = Modifier.testTag("voice_eclipse_orb")
                )
            }

            // Softly fading live transcript / prompt text matching center reference screen
            val displayCopy = when {
                transcriptText.isNotBlank() -> transcriptText
                isListening -> "Dinliyorum… konuşmaya başlayabilirsin, Zero Index anında yanıtlayacak."
                else -> "Sadece konuş ve anında yardım al, her an yanında kişisel bir yapay zeka asistanın varmış gibi."
            }

            Text(
                text = displayCopy,
                style = MaterialTheme.typography.bodyLarge.copy(
                    lineHeight = 23.sp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.96f),
                            Color.White.copy(alpha = 0.68f),
                            Color.White.copy(alpha = 0.34f)
                        )
                    )
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .padding(horizontal = 16.dp, vertical = 16.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Bottom 3-button dock — identical to center reference screen:
            // Left frosted sparkle button, Center white mic button in frosted outer ring, Right frosted X button
            Row(
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
                    .padding(bottom = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                GlassCircleButton(
                    onClick = onCycleMode,
                    size = 56.dp,
                    modifier = Modifier.testTag("voice_cycle_mode_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoFixHigh,
                        contentDescription = "Mod Değiştir",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }

                // Center solid white mic button nested inside a translucent halo ring
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleMic)
                        .testTag("voice_mic_primary_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier.size(86.dp),
                        shape = CircleShape,
                        color = Color.White.copy(alpha = if (isListening) 0.24f else 0.14f),
                        border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.42f))
                    ) {}

                    Surface(
                        modifier = Modifier.size(66.dp),
                        shape = CircleShape,
                        color = Color.White,
                        shadowElevation = 10.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                contentDescription = stringResource(R.string.chat_voice_input),
                                tint = Color(0xFF0A0D14),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }

                GlassCircleButton(
                    onClick = onClose,
                    size = 56.dp,
                    modifier = Modifier.testTag("voice_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_cancel),
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}
