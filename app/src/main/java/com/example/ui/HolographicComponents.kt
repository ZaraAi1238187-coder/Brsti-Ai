package com.example.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonCyanGlow
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianSurface
import java.io.File
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ZaraCharacterImage(
    customCharacterPath: String?,
    fullStage: Boolean,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    val fallbackRes = if (fullStage) R.drawable.img_zara_user_character else R.drawable.ic_zara_chest_portrait

    if (!customCharacterPath.isNullOrBlank()) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(File(customCharacterPath))
                .crossfade(true)
                .build(),
            contentDescription = contentDescription,
            contentScale = contentScale,
            alignment = Alignment.TopCenter,
            placeholder = painterResource(id = fallbackRes),
            error = painterResource(id = fallbackRes),
            modifier = modifier
        )
    } else {
        Image(
            painter = painterResource(id = fallbackRes),
            contentDescription = contentDescription,
            contentScale = contentScale,
            alignment = Alignment.TopCenter,
            modifier = modifier
        )
    }
}

@Composable
fun ZaraFullStageBackdrop(
    customCharacterPath: String?,
    isSpeaking: Boolean = false,
    isListening: Boolean = false,
    isThinking: Boolean = false,
    dimScrimAlpha: Float = 0.25f,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "zara_fullstage_motion")
    val breathScale by infinite.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isSpeaking || isListening) 1.045f else 1.028f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isSpeaking || isListening) 1800 else 4400,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath_scale"
    )
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "particle_drift"
    )
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianDeep)
    ) {
        // Full-Screen Living High-Graphics Character Layer
        ZaraCharacterImage(
            customCharacterPath = customCharacterPath,
            fullStage = true,
            contentDescription = stringResource(id = R.string.zara_avatar_cd),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = breathScale
                    scaleY = breathScale
                    translationY = (1f - breathScale) * 280f
                }
        )

        // Cinematic Edge Scrim + Reactive Holographic Energy & Floating Neural Particles
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Top & bottom gradient scrim so HUD & subtitles stay razor sharp while Zara glows cleanly in center
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to ObsidianDeep.copy(alpha = (0.72f + dimScrimAlpha * 0.4f).coerceAtMost(0.95f)),
                        0.22f to ObsidianDeep.copy(alpha = dimScrimAlpha * 0.55f),
                        0.55f to ObsidianDeep.copy(alpha = dimScrimAlpha * 0.45f),
                        0.78f to ObsidianDeep.copy(alpha = (0.68f + dimScrimAlpha * 0.35f).coerceAtMost(0.94f)),
                        1.0f to ObsidianDeep.copy(alpha = 0.96f)
                    )
                )
            )

            // Reactive holographic halo behind/around character when speaking, listening, or thinking
            val haloAlpha = when {
                isListening -> 0.32f
                isSpeaking -> 0.28f
                isThinking -> 0.24f
                else -> 0.12f
            }
            val haloColor = if (isListening) ElectricViolet else NeonCyan
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(haloColor.copy(alpha = haloAlpha), Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.36f),
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.5f, h * 0.36f)
            )

            // Subtle holographic scanline sweeping downward
            val scanY = drift * h
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, NeonCyan.copy(alpha = 0.22f), Color.Transparent)
                ),
                start = Offset(0f, scanY),
                end = Offset(w, scanY),
                strokeWidth = 2.dp.toPx()
            )

            // Live reactive voice spectrum wave near lower torso when active
            if (isSpeaking || isListening || isThinking) {
                val barCount = 26
                val baseY = h * 0.64f
                val step = w / (barCount + 4)
                for (i in 0 until barCount) {
                    val x = step * (i + 2)
                    val envelope = sin((i.toFloat() / barCount) * Math.PI).toFloat()
                    val energy = abs(sin(Math.toRadians(wavePhase.toDouble() + i * 24.0))).toFloat()
                    val halfHeight = (8.dp.toPx() + 26.dp.toPx() * energy) * envelope
                    drawLine(
                        color = (if (i % 2 == 0) NeonCyan else ElectricViolet).copy(alpha = 0.78f),
                        start = Offset(x, baseY - halfHeight),
                        end = Offset(x, baseY + halfHeight),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }

            // Drifting glowing bioluminescent stardust particles
            val particleCount = 22
            for (i in 0 until particleCount) {
                val seed = i * 41.7f
                val px = ((seed * 17f) % w + sin((drift * 6.283f + i).toDouble()).toFloat() * 20f)
                val py = (h - ((drift * h + i * (h / particleCount)) % h))
                val r = 1.6f + (i % 3) * 1.2f
                val pColor = if (i % 2 == 0) NeonCyanGlow else ElectricViolet
                drawCircle(
                    color = pColor.copy(alpha = 0.32f + (i % 4) * 0.12f),
                    radius = r,
                    center = Offset(px.coerceIn(0f, w), py.coerceIn(0f, h))
                )
            }
        }

        content()
    }
}

@Composable
fun HighGraphicsBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "backdrop_particles")
    val drift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "drift"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianDeep)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_zara_cosmic_admin_bg_1797436581700),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.68f)
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        ObsidianDeep.copy(alpha = 0.62f),
                        ObsidianDeep.copy(alpha = 0.34f),
                        ObsidianDeep.copy(alpha = 0.86f)
                    )
                )
            )

            val particleCount = 28
            for (i in 0 until particleCount) {
                val seed = i * 37.3f
                val px = ((seed * 19f) % w + sin((drift * 6.283f + i).toDouble()).toFloat() * 22f)
                val py = ((h - ((drift * h + i * (h / particleCount)) % h)))
                val r = 1.8f + (i % 4) * 1.2f
                val color = if (i % 2 == 0) NeonCyanGlow else ElectricViolet
                drawCircle(
                    color = color.copy(alpha = 0.34f + (i % 4) * 0.12f),
                    radius = r,
                    center = Offset(px.coerceIn(0f, w), py.coerceIn(0f, h))
                )
            }
        }

        content()
    }
}

@Composable
fun ZaraCharacterAvatar(
    size: Dp,
    isSpeaking: Boolean,
    isListening: Boolean,
    isThinking: Boolean,
    customCharacterPath: String? = null,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "zara_character_anim")
    val outerAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isThinking || isSpeaking) 5200 else 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "outer_angle"
    )
    val innerAngle by infinite.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isListening) 3800 else 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "inner_angle"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isSpeaking || isListening) 550 else 2200,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val floatOffsetY by infinite.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float_y"
    )

    val activeAccent = when {
        isListening -> ElectricViolet
        isSpeaking -> NeonCyan
        isThinking -> NeonCyanGlow
        else -> NeonCyan.copy(alpha = 0.85f)
    }

    Box(
        modifier = modifier
            .size(size)
            .offset(y = floatOffsetY.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val baseRadius = this.size.minDimension / 2f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        activeAccent.copy(alpha = if (isSpeaking || isListening) 0.42f else 0.24f),
                        ElectricViolet.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = baseRadius * pulse
                ),
                radius = baseRadius * pulse,
                center = center
            )

            rotate(degrees = outerAngle, pivot = center) {
                val stroke = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(Color.Transparent, NeonCyan, ElectricViolet, Color.Transparent)
                    ),
                    startAngle = 0f,
                    sweepAngle = 145f,
                    useCenter = false,
                    style = stroke
                )
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(Color.Transparent, ElectricViolet, NeonCyanGlow, Color.Transparent)
                    ),
                    startAngle = 190f,
                    sweepAngle = 115f,
                    useCenter = false,
                    style = stroke
                )
            }

            rotate(degrees = innerAngle, pivot = center) {
                val inset = 9.dp.toPx()
                val arcSize = androidx.compose.ui.geometry.Size(
                    this.size.width - inset * 2,
                    this.size.height - inset * 2
                )
                drawArc(
                    color = activeAccent.copy(alpha = 0.65f),
                    startAngle = 25f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            if (isSpeaking || isListening || isThinking) {
                val bars = 24
                for (i in 0 until bars) {
                    val angleRad = Math.toRadians((i * (360.0 / bars)) + outerAngle * 0.5)
                    val wave = 0.4f + 0.6f * abs(sin((i * 1.4f + outerAngle * 0.12f).toDouble()).toFloat())
                    val innerR = baseRadius * 0.84f
                    val outerR = innerR + (6.dp.toPx() * wave * pulse)
                    val start = Offset(
                        center.x + (cos(angleRad) * innerR).toFloat(),
                        center.y + (sin(angleRad) * innerR).toFloat()
                    )
                    val end = Offset(
                        center.x + (cos(angleRad) * outerR).toFloat(),
                        center.y + (sin(angleRad) * outerR).toFloat()
                    )
                    drawLine(
                        color = if (i % 2 == 0) NeonCyan else ElectricViolet,
                        start = start,
                        end = end,
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        val portraitSize = size * 0.78f
        Box(
            modifier = Modifier
                .size(portraitSize)
                .clip(CircleShape)
                .border(
                    width = 2.dp,
                    brush = Brush.linearGradient(listOf(NeonCyan, ElectricViolet)),
                    shape = CircleShape
                )
                .background(ObsidianDeep)
        ) {
            ZaraCharacterImage(
                customCharacterPath = customCharacterPath,
                fullStage = false,
                contentDescription = stringResource(id = R.string.zara_avatar_cd),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    borderColors: List<Color> = listOf(
        NeonCyan.copy(alpha = 0.45f),
        ElectricViolet.copy(alpha = 0.35f)
    ),
    containerColor: Color = ObsidianSurface.copy(alpha = 0.82f),
    cornerRadius: Dp = 20.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(borderColors)
        ),
        tonalElevation = 4.dp
    ) {
        Box(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}
