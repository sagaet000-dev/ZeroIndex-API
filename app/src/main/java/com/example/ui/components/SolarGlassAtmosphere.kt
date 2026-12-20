package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CobaltBlueCore
import com.example.ui.theme.CobaltDeepNavy
import com.example.ui.theme.CobaltSkyHighlight
import com.example.ui.theme.FrostedGlassBorder
import com.example.ui.theme.FrostedGlassFill
import com.example.ui.theme.SolarAmberMist
import com.example.ui.theme.SolarEmberDeep
import com.example.ui.theme.SolarOrangeBright
import com.example.ui.theme.SolarOrangeCore
import com.example.ui.theme.VoidObsidian

enum class AtmosphereVariant {
    WELCOME,
    VOICE,
    CHAT,
    SETTINGS
}

/**
 * Full-bleed atmospheric obsidian + luminous solar orange + electric cobalt mesh backdrop
 * matching the reference screens identically.
 */
@Composable
fun SolarGlassBackground(
    variant: AtmosphereVariant,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(VoidObsidian)
            .drawBehind {
                val w = size.width
                val h = size.height

                when (variant) {
                    AtmosphereVariant.WELCOME -> {
                        // Top-left luminous sky/cobalt blue wash
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    CobaltSkyHighlight.copy(alpha = 0.88f),
                                    CobaltBlueCore.copy(alpha = 0.72f),
                                    CobaltDeepNavy.copy(alpha = 0.35f),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.14f, h * 0.22f),
                                radius = maxOf(w, h) * 0.75f
                            )
                        )
                        // Center soft warm silvery-peach atmospheric blend
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    SolarAmberMist.copy(alpha = 0.72f),
                                    SolarOrangeBright.copy(alpha = 0.32f),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.36f, h * 0.56f),
                                radius = maxOf(w, h) * 0.62f
                            )
                        )
                        // Bottom blazing solar orange/amber wash
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    SolarOrangeBright.copy(alpha = 0.96f),
                                    SolarOrangeCore.copy(alpha = 0.90f),
                                    SolarEmberDeep.copy(alpha = 0.55f),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.42f, h * 0.95f),
                                radius = maxOf(w, h) * 0.72f
                            )
                        )
                        // Deep obsidian shadow pocket on upper-right edge for strong contrast
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    VoidObsidian.copy(alpha = 0.94f),
                                    VoidObsidian.copy(alpha = 0.68f),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.92f, h * 0.14f),
                                radius = maxOf(w, h) * 0.56f
                            )
                        )
                    }

                    AtmosphereVariant.VOICE -> {
                        // Top-right electric cobalt blue glow
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    CobaltSkyHighlight.copy(alpha = 0.62f),
                                    CobaltBlueCore.copy(alpha = 0.78f),
                                    CobaltDeepNavy.copy(alpha = 0.35f),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.92f, h * 0.12f),
                                radius = maxOf(w, h) * 0.62f
                            )
                        )
                        // Lower-right warm golden mist rising behind the orb
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    SolarAmberMist.copy(alpha = 0.68f),
                                    SolarOrangeBright.copy(alpha = 0.45f),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.85f, h * 0.64f),
                                radius = maxOf(w, h) * 0.54f
                            )
                        )
                        // Bottom full solar orange glow behind the mic controls
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    SolarOrangeBright.copy(alpha = 0.95f),
                                    SolarOrangeCore.copy(alpha = 0.88f),
                                    SolarEmberDeep.copy(alpha = 0.42f),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.62f, h * 0.98f),
                                radius = maxOf(w, h) * 0.62f
                            )
                        )
                        // Deep obsidian left-to-center void framing the eclipse orb
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    VoidObsidian.copy(alpha = 0.95f),
                                    VoidObsidian.copy(alpha = 0.70f),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.12f, h * 0.45f),
                                radius = maxOf(w, h) * 0.62f
                            )
                        )
                    }

                    AtmosphereVariant.CHAT -> {
                        // Top-right blazing solar orange-amber glow
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    SolarOrangeBright.copy(alpha = 0.95f),
                                    SolarOrangeCore.copy(alpha = 0.85f),
                                    SolarEmberDeep.copy(alpha = 0.45f),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.92f, h * 0.08f),
                                radius = maxOf(w, h) * 0.65f
                            )
                        )
                        // Mid-right luminous pale warm mist
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFF6D4B8).copy(alpha = 0.58f),
                                    SolarAmberMist.copy(alpha = 0.36f),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.96f, h * 0.52f),
                                radius = maxOf(w, h) * 0.54f
                            )
                        )
                        // Bottom-right electric cobalt blue glow behind the composer bar
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    CobaltSkyHighlight.copy(alpha = 0.62f),
                                    CobaltBlueCore.copy(alpha = 0.90f),
                                    CobaltDeepNavy.copy(alpha = 0.55f),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.84f, h * 0.94f),
                                radius = maxOf(w, h) * 0.64f
                            )
                        )
                        // Deep obsidian left void ensuring crisp legibility for AI messages
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    VoidObsidian.copy(alpha = 0.96f),
                                    VoidObsidian.copy(alpha = 0.72f),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.08f, h * 0.48f),
                                radius = maxOf(w, h) * 0.68f
                            )
                        )
                    }

                    AtmosphereVariant.SETTINGS -> {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    CobaltBlueCore.copy(alpha = 0.55f),
                                    CobaltDeepNavy.copy(alpha = 0.25f),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.90f, h * 0.14f),
                                radius = maxOf(w, h) * 0.60f
                            )
                        )
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    SolarOrangeCore.copy(alpha = 0.58f),
                                    SolarEmberDeep.copy(alpha = 0.28f),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.15f, h * 0.92f),
                                radius = maxOf(w, h) * 0.62f
                            )
                        )
                    }
                }
            },
        content = content
    )
}

/**
 * Circular frosted-glass icon button matching the exact visual style of the reference design
 * while preserving the mandatory 48.dp minimum interactive target.
 */
@Composable
fun GlassCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    fillColor: Color = FrostedGlassFill,
    borderColor: Color = FrostedGlassBorder,
    enabled: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    Surface(
        modifier = modifier
            .size(size.coerceAtLeast(48.dp))
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        shape = CircleShape,
        color = fillColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

/**
 * Frosted glass pill container matching the reference top pill, suggestion chips,
 * "Generate..." action pill, and bottom composer bar.
 */
@Composable
fun GlassPillSurface(
    modifier: Modifier = Modifier,
    fillColor: Color = FrostedGlassFill,
    borderColor: Color = FrostedGlassBorder,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = fillColor,
        border = BorderStroke(1.dp, borderColor),
        content = content
    )
}

/**
 * High-precision 3D Solar-Cobalt Eclipse Orb matching the centerpiece of the Voice Assistant
 * reference screen — dark obsidian core framed by glowing solar orange top-right and electric
 * sapphire bottom-left refractive glass arcs.
 */
@Composable
fun EclipseVoiceOrb(
    isListening: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "eclipse_orb")
    val breathScale by infiniteTransition.animateFloat(
        initialValue = if (isListening) 0.96f else 0.985f,
        targetValue = if (isListening) 1.05f else 1.015f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isListening) 1_100 else 2_800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_breath"
    )
    val rimDrift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isListening) 8_000 else 18_000,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_drift"
    )

    Canvas(modifier = modifier.size(228.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val baseRadius = (size.minDimension / 2f) * 0.80f * breathScale

        // 1. Soft atmospheric ambient glow behind the sphere
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    SolarOrangeBright.copy(alpha = if (isListening) 0.55f else 0.36f),
                    CobaltBlueCore.copy(alpha = if (isListening) 0.35f else 0.22f),
                    Color.Transparent
                ),
                center = Offset(center.x + baseRadius * 0.14f, center.y - baseRadius * 0.10f),
                radius = baseRadius * 1.48f
            ),
            radius = baseRadius * 1.48f,
            center = center
        )

        // 2. Deep obsidian core sphere
        drawCircle(
            color = Color(0xFF040509),
            radius = baseRadius,
            center = center
        )

        // 3. Warm solar crescent interior bloom on upper-right of the eclipse sphere
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFF1D6).copy(alpha = 0.92f),
                    SolarOrangeBright.copy(alpha = 0.85f),
                    SolarEmberDeep.copy(alpha = 0.52f),
                    Color.Transparent
                ),
                center = Offset(center.x + baseRadius * 0.52f, center.y - baseRadius * 0.44f),
                radius = baseRadius * 0.92f
            ),
            radius = baseRadius * 0.99f,
            center = center
        )

        // 4. Cool sapphire-cobalt crescent interior reflection on bottom-left
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    CobaltSkyHighlight.copy(alpha = 0.78f),
                    CobaltBlueCore.copy(alpha = 0.72f),
                    Color(0xFF312E81).copy(alpha = 0.35f),
                    Color.Transparent
                ),
                center = Offset(center.x - baseRadius * 0.48f, center.y + baseRadius * 0.52f),
                radius = baseRadius * 0.88f
            ),
            radius = baseRadius * 0.99f,
            center = center
        )

        // 5. Inner black eclipse disk (slightly offset down-left to reveal the glowing top-right corona)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF030408),
                    Color(0xFF05060B),
                    Color(0xE606070D),
                    Color.Transparent
                ),
                center = Offset(center.x - baseRadius * 0.11f, center.y + baseRadius * 0.08f),
                radius = baseRadius * 0.92f
            ),
            radius = baseRadius * 0.92f,
            center = Offset(center.x - baseRadius * 0.08f, center.y + baseRadius * 0.06f)
        )

        // 6. Luminous refractive double-glass outer rim (solar orange -> white -> cobalt blue)
        rotate(degrees = if (isListening) rimDrift * 0.18f else 0f, pivot = center) {
            drawCircle(
                brush = Brush.sweepGradient(
                    0.00f to SolarOrangeBright,
                    0.18f to CobaltSkyHighlight,
                    0.35f to CobaltBlueCore,
                    0.50f to Color(0xFF7C3AED).copy(alpha = 0.85f),
                    0.68f to Color(0xFFFFF5E1),
                    0.82f to SolarOrangeBright,
                    1.00f to SolarOrangeBright,
                    center = center
                ),
                radius = baseRadius,
                center = center,
                style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // 7. Crisp inner white-gold specular glass highlight rim
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFFFFF4DC).copy(alpha = 0.95f),
                    SolarOrangeBright.copy(alpha = 0.45f),
                    CobaltSkyHighlight.copy(alpha = 0.90f)
                ),
                start = Offset(center.x + baseRadius * 0.65f, center.y - baseRadius * 0.75f),
                end = Offset(center.x - baseRadius * 0.65f, center.y + baseRadius * 0.75f)
            ),
            radius = baseRadius - 3.dp.toPx(),
            center = center,
            style = Stroke(width = 1.6.dp.toPx())
        )

        // 8. Outer chromatic glass halo ring
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.55f),
                    SolarOrangeCore.copy(alpha = 0.35f),
                    CobaltSkyHighlight.copy(alpha = 0.55f)
                ),
                start = Offset(center.x, center.y - baseRadius),
                end = Offset(center.x, center.y + baseRadius)
            ),
            radius = baseRadius + 4.dp.toPx(),
            center = center,
            style = Stroke(width = 1.2.dp.toPx())
        )
    }
}
