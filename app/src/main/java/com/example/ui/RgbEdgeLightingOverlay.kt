package com.example.ui

import android.graphics.Matrix
import android.graphics.SweepGradient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp

data class EdgeLightingPreset(
    val key: String,
    val label: String,
    val colors: List<Color>,
    val previewColor: Color
)

val ZARA_EDGE_LIGHTING_PRESETS: List<EdgeLightingPreset> = listOf(
    EdgeLightingPreset(
        key = "rainbow",
        label = "Rainbow RGB",
        colors = listOf(
            Color(0xFFFF006E),
            Color(0xFFFFBE0B),
            Color(0xFF00F5D4),
            Color(0xFF3A86FF),
            Color(0xFF9B5DE5),
            Color(0xFFFF006E)
        ),
        previewColor = Color(0xFFFF006E)
    ),
    EdgeLightingPreset(
        key = "cyber",
        label = "Neon Pink-Cyan",
        colors = listOf(
            Color(0xFFEC4899),
            Color(0xFF00E5FF),
            Color(0xFFA855F7),
            Color(0xFF00E5FF),
            Color(0xFFEC4899)
        ),
        previewColor = Color(0xFF00E5FF)
    ),
    EdgeLightingPreset(
        key = "aurora",
        label = "Aurora Glow",
        colors = listOf(
            Color(0xFF10B981),
            Color(0xFF38BDF8),
            Color(0xFF8B5CF6),
            Color(0xFF34D399),
            Color(0xFF10B981)
        ),
        previewColor = Color(0xFF10B981)
    ),
    EdgeLightingPreset(
        key = "sunset",
        label = "Fire Sunset",
        colors = listOf(
            Color(0xFFFF4D6D),
            Color(0xFFFF9E00),
            Color(0xFFFFEA00),
            Color(0xFFFF006E),
            Color(0xFFFF4D6D)
        ),
        previewColor = Color(0xFFFF9E00)
    ),
    EdgeLightingPreset(
        key = "ice",
        label = "Ice Plasma",
        colors = listOf(
            Color(0xFF3B82F6),
            Color(0xFF93C5FD),
            Color(0xFFFFFFFF),
            Color(0xFF60A5FA),
            Color(0xFF3B82F6)
        ),
        previewColor = Color(0xFF3B82F6)
    ),
    EdgeLightingPreset(
        key = "off",
        label = "Off",
        colors = listOf(Color.Transparent, Color.Transparent),
        previewColor = Color(0xFF64748B)
    )
)

fun resolveEdgeLightingPreset(key: String): EdgeLightingPreset {
    return ZARA_EDGE_LIGHTING_PRESETS.firstOrNull { it.key == key }
        ?: ZARA_EDGE_LIGHTING_PRESETS.first()
}

/**
 * FIXED Perimeter-Only RGB Edge Lighting:
 * The rounded rectangle NEVER rotates across the screen!
 * Instead, only the Shader Matrix rotates smoothly so the glowing neon colors flow strictly
 * along the 4 outer edges of the phone screen like flagship Samsung/Xiaomi Edge Lighting.
 */
@Composable
fun RgbEdgeLightingOverlay(
    styleKey: String,
    active: Boolean,
    intensePulse: Boolean,
    modifier: Modifier = Modifier
) {
    val preset = resolveEdgeLightingPreset(styleKey)
    val shouldShow = active && preset.key != "off"

    AnimatedVisibility(
        visible = shouldShow,
        enter = fadeIn(tween(240)),
        exit = fadeOut(tween(320)),
        modifier = modifier
    ) {
        val infinite = rememberInfiniteTransition(label = "rgb_edge_perimeter")
        val phaseDegrees by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (intensePulse) 1800 else 3400,
                    easing = LinearEasing
                ),
                repeatMode = RepeatMode.Restart
            ),
            label = "rgb_phase"
        )
        val pulseAlpha by infinite.animateFloat(
            initialValue = if (intensePulse) 0.78f else 0.56f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (intensePulse) 600 else 1500),
                repeatMode = RepeatMode.Reverse
            ),
            label = "rgb_pulse"
        )

        val argbColors = remember(preset.key) {
            preset.colors.map { it.toArgb() }.toIntArray()
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            if (size.width <= 0f || size.height <= 0f) return@Canvas
            val cx = size.width / 2f
            val cy = size.height / 2f

            // Rotate ONLY the gradient shader matrix — the drawn border stays 100% locked to the screen edges!
            val shader = SweepGradient(cx, cy, argbColors, null).apply {
                val matrix = Matrix()
                matrix.setRotate(phaseDegrees, cx, cy)
                setLocalMatrix(matrix)
            }
            val perimeterBrush = ShaderBrush(shader)
            val cornerRadius = CornerRadius(30.dp.toPx(), 30.dp.toPx())

            // Layer 1: Soft outer ambient neon bloom tucked cleanly along the 4 edges
            val outerStroke = if (intensePulse) 14.dp.toPx() else 10.dp.toPx()
            drawRoundRect(
                brush = perimeterBrush,
                topLeft = Offset(outerStroke * 0.25f, outerStroke * 0.25f),
                size = Size(size.width - outerStroke * 0.5f, size.height - outerStroke * 0.5f),
                cornerRadius = cornerRadius,
                alpha = 0.28f * pulseAlpha,
                style = Stroke(width = outerStroke)
            )

            // Layer 2: Mid glowing neon rim strictly hugging the perimeter
            val midStroke = if (intensePulse) 7.dp.toPx() else 5.dp.toPx()
            drawRoundRect(
                brush = perimeterBrush,
                topLeft = Offset(midStroke * 0.35f, midStroke * 0.35f),
                size = Size(size.width - midStroke * 0.7f, size.height - midStroke * 0.7f),
                cornerRadius = cornerRadius,
                alpha = 0.66f * pulseAlpha,
                style = Stroke(width = midStroke)
            )

            // Layer 3: Sharp vibrant core LED strip along the screen border
            val coreStroke = if (intensePulse) 3.2.dp.toPx() else 2.4.dp.toPx()
            drawRoundRect(
                brush = perimeterBrush,
                topLeft = Offset(coreStroke * 0.5f, coreStroke * 0.5f),
                size = Size(size.width - coreStroke, size.height - coreStroke),
                cornerRadius = cornerRadius,
                alpha = 0.96f * pulseAlpha,
                style = Stroke(width = coreStroke)
            )
        }
    }
}
