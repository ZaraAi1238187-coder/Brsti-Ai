package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.HindiVoiceController
import com.example.data.ZaraAwakeningAudioEngine
import com.example.ui.theme.PlusJakartaSansFontFamily
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private enum class OnboardingStage {
    SPLASH,
    AWAKENING,
    GEMINI_KEY_SETUP,
    PERMISSIONS_SETUP,
    SYSTEM_SETUP,
    FINAL_READY
}

private enum class AwakeningPhase {
    WAIT_TOUCH,        // 00:02 - 00:07: "Roshni ko chhuo"
    WAKING_UP,         // 00:08 - 00:11: "Main... jaag rahi hoon."
    CONSTELLATION,     // 00:12 - 00:18: Neural web + "Tum jo kahoge, main yaad rakhungi."
    FEATURE_ICONS,     // 00:19 - 00:26: 7 floating feature medallions orbiting
    ALMOST_THERE,      // 00:27 - 00:29: "Bas ek kadam baaki hai..."
    IMPLOSION,         // 00:30 - 00:31: Rapid inward suction collapse
    IDENTITY_REVEAL    // 00:32 - 00:38: "Z a r a" + "Tumhari AI, Tumhari awaaz." + CTA
}

private data class OrbitFeatureItem(
    val label: String,
    val icon: ImageVector,
    val angleDeg: Double
)

private val ORBIT_FEATURES = listOf(
    OrbitFeatureItem("Call", Icons.Outlined.Call, -90.0),
    OrbitFeatureItem("WhatsApp", Icons.Outlined.ChatBubbleOutline, -38.0),
    OrbitFeatureItem("YouTube", Icons.Outlined.PlayCircleOutline, 14.0),
    OrbitFeatureItem("Alarm", Icons.Outlined.Alarm, 64.0),
    OrbitFeatureItem("Phone chalana", Icons.Outlined.TouchApp, 116.0),
    OrbitFeatureItem("Gaane", Icons.Outlined.MusicNote, 166.0),
    OrbitFeatureItem("Yaad dilana", Icons.Outlined.NotificationsNone, 218.0)
)

private data class NeuralNode(
    val normX: Float,
    val normY: Float,
    val ringIndex: Int,
    val isGold: Boolean,
    val phase: Float
)

@Composable
fun FirstLaunchIntroScreen(
    customCharacterPath: String?,
    existingGeminiKey: String = "",
    existingUserName: String = "",
    elevenLabsApiKey: String = "",
    elevenLabsVoiceId: String = "",
    voicePresetKey: String = "nanachan",
    appLanguage: String = "bn",
    startDirectlyAtGeminiKey: Boolean = false,
    onSaveUserName: (String) -> Unit = {},
    onSaveGeminiKey: (String) -> Unit,
    onIntroFinished: () -> Unit
) {
    val context = LocalContext.current
    val introVoice = remember(context) { HindiVoiceController(context) }
    val sfxEngine = remember { ZaraAwakeningAudioEngine() }
    var isMuted by remember { mutableStateOf(false) }
    val splashProgress = remember { Animatable(0f) }

    var stage by remember(startDirectlyAtGeminiKey) {
        mutableStateOf(
            if (startDirectlyAtGeminiKey) OnboardingStage.GEMINI_KEY_SETUP else OnboardingStage.SPLASH
        )
    }

    LaunchedEffect(elevenLabsApiKey, voicePresetKey, appLanguage, existingGeminiKey) {
        introVoice.configureGeminiApiKey(existingGeminiKey)
        introVoice.configureElevenLabs(elevenLabsApiKey, "")
        introVoice.applyVoicePreset(voicePresetKey)
        introVoice.setLanguage(appLanguage)
        introVoice.setGirlfriendMode(false)
    }

    LaunchedEffect(stage, isMuted) {
        if (!isMuted && stage != OnboardingStage.SPLASH) {
            sfxEngine.startCosmicAmbientPad()
        } else {
            sfxEngine.stopCosmicAmbientPad()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            introVoice.release()
            sfxEngine.release()
        }
    }

    fun speakIfAllowed(hindiLine: String) {
        if (!isMuted) {
            introVoice.speakHindi(hindiLine)
        }
    }

    fun toggleMute() {
        isMuted = !isMuted
        sfxEngine.muted = isMuted
        if (isMuted) {
            introVoice.stopSpeaking()
        } else if (stage != OnboardingStage.SPLASH) {
            sfxEngine.startCosmicAmbientPad()
        }
    }

    // High-graphics character loading screen (0% -> 100%) before "Roshni ko chhuo"
    LaunchedEffect(stage) {
        if (stage == OnboardingStage.SPLASH) {
            splashProgress.snapTo(0.05f)
            splashProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 2000, easing = FastOutSlowInEasing)
            )
            delay(220L)
            stage = OnboardingStage.AWAKENING
        }
    }

    Crossfade(
        targetState = stage,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "onboarding_stage_crossfade"
    ) { currentStage ->
        when (currentStage) {
            OnboardingStage.SPLASH -> {
                ZaraDreamyCharacterSplash(
                    customCharacterPath = customCharacterPath,
                    loadingProgress = splashProgress.value
                )
            }

            OnboardingStage.AWAKENING -> {
                CosmicAwakeningStep(
                    isMuted = isMuted,
                    sfxEngine = sfxEngine,
                    onToggleMute = ::toggleMute,
                    onSpeakLine = ::speakIfAllowed,
                    onSkipToKeySetup = {
                        introVoice.stopSpeaking()
                        stage = OnboardingStage.GEMINI_KEY_SETUP
                    },
                    onContinueToKeySetup = {
                        introVoice.stopSpeaking()
                        stage = OnboardingStage.GEMINI_KEY_SETUP
                    }
                )
            }

            OnboardingStage.GEMINI_KEY_SETUP -> {
                GeminiKeySetupStep(
                    existingSavedKey = existingGeminiKey,
                    existingUserName = existingUserName,
                    isMuted = isMuted,
                    onToggleMute = ::toggleMute,
                    onSpeakLine = ::speakIfAllowed,
                    onSaveKeyAndContinue = { savedKey, enteredName ->
                        introVoice.stopSpeaking()
                        if (enteredName.isNotBlank()) {
                            onSaveUserName(enteredName)
                        }
                        onSaveGeminiKey(savedKey)
                        if (startDirectlyAtGeminiKey) {
                            onIntroFinished()
                        } else {
                            stage = OnboardingStage.PERMISSIONS_SETUP
                        }
                    },
                    onSkipKeySetup = {
                        introVoice.stopSpeaking()
                        if (startDirectlyAtGeminiKey) {
                            onIntroFinished()
                        } else {
                            stage = OnboardingStage.PERMISSIONS_SETUP
                        }
                    }
                )
            }

            OnboardingStage.PERMISSIONS_SETUP -> {
                PermissionsSetupStep(
                    isMuted = isMuted,
                    onToggleMute = ::toggleMute,
                    onSpeakLine = ::speakIfAllowed,
                    onContinueToSystemStep = {
                        stage = OnboardingStage.SYSTEM_SETUP
                    }
                )
            }

            OnboardingStage.SYSTEM_SETUP -> {
                SystemSetupStep(
                    isMuted = isMuted,
                    onToggleMute = ::toggleMute,
                    onSpeakLine = ::speakIfAllowed,
                    onCompleteSystemSetup = {
                        introVoice.stopSpeaking()
                        stage = OnboardingStage.FINAL_READY
                    }
                )
            }

            OnboardingStage.FINAL_READY -> {
                FinalReadyStep(
                    sfxEngine = sfxEngine,
                    onSpeakLine = ::speakIfAllowed,
                    onFinishedAllOnboarding = {
                        introVoice.stopSpeaking()
                        onIntroFinished()
                    }
                )
            }
        }
    }
}

@Composable
private fun CosmicAwakeningStep(
    isMuted: Boolean,
    sfxEngine: ZaraAwakeningAudioEngine,
    onToggleMute: () -> Unit,
    onSpeakLine: (String) -> Unit,
    onSkipToKeySetup: () -> Unit,
    onContinueToKeySetup: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    var phase by remember { mutableStateOf(AwakeningPhase.WAIT_TOUCH) }
    var visibleFeatureCount by remember { mutableIntStateOf(0) }
    var showIdentityButton by remember { mutableStateOf(false) }

    val constellationScale = remember { Animatable(0f) }
    val constellationAlpha = remember { Animatable(0f) }
    val awakeningBurst = remember { Animatable(0f) }

    // Precompute rich spherical neural mesh nodes & neighbor edges once
    val (neuralNodes, neuralEdges) = remember { buildNeuralConstellationGeometry() }

    val infinite = rememberInfiniteTransition(label = "awakening_motion")
    val orbBreath by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_breath"
    )
    val slowSpin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 48000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "neural_spin"
    )
    val twinkleTime by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "gold_synapse_twinkle"
    )

    // Choreograph the exact video timeline once the user touches the light!
    LaunchedEffect(phase) {
        when (phase) {
            AwakeningPhase.WAKING_UP -> {
                sfxEngine.playOrbTouchSwell()
                onSpeakLine("আমি... জেগে উঠছি।")
                awakeningBurst.snapTo(0f)
                awakeningBurst.animateTo(1f, animationSpec = tween(1600, easing = FastOutSlowInEasing))
                delay(1800L)
                phase = AwakeningPhase.CONSTELLATION
            }

            AwakeningPhase.CONSTELLATION -> {
                sfxEngine.playConstellationBloom()
                constellationAlpha.snapTo(1f)
                constellationScale.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 2200, easing = FastOutSlowInEasing)
                )
                onSpeakLine("তুমি যা বলবে, আমি সব মনে রাখব।")
                delay(4100L)
                phase = AwakeningPhase.FEATURE_ICONS
            }

            AwakeningPhase.FEATURE_ICONS -> {
                onSpeakLine("কল, অ্যালার্ম, গান, রিমাইন্ডার... সব আমি সামলে নেব।")
                visibleFeatureCount = 0
                for (i in 1..ORBIT_FEATURES.size) {
                    visibleFeatureCount = i
                    sfxEngine.playFeatureIconPop(i - 1)
                    delay(460L)
                }
                delay(2400L)
                phase = AwakeningPhase.ALMOST_THERE
            }

            AwakeningPhase.ALMOST_THERE -> {
                onSpeakLine("আর মাত্র... এক ধাপ বাকি।")
                constellationAlpha.animateTo(0.45f, animationSpec = tween(600))
                delay(2400L)
                phase = AwakeningPhase.IMPLOSION
            }

            AwakeningPhase.IMPLOSION -> {
                sfxEngine.playCollapseWhoosh()
                constellationScale.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing)
                )
                constellationAlpha.snapTo(0f)
                visibleFeatureCount = 0
                delay(150L)
                phase = AwakeningPhase.IDENTITY_REVEAL
            }

            AwakeningPhase.IDENTITY_REVEAL -> {
                sfxEngine.playIdentityChord()
                onSpeakLine("বৃষ্টি। তোমার এআই, তোমার মিষ্টি কণ্ঠ। চলো, শুরু করি।")
                delay(1900L)
                showIdentityButton = true
            }

            AwakeningPhase.WAIT_TOUCH -> Unit
        }
    }

    val featuresDimAlpha by animateFloatAsState(
        targetValue = when (phase) {
            AwakeningPhase.FEATURE_ICONS -> 1f
            AwakeningPhase.ALMOST_THERE -> 0.42f
            AwakeningPhase.IMPLOSION -> 0f
            else -> 0f
        },
        animationSpec = tween(durationMillis = 520),
        label = "features_dim_alpha"
    )

    val orbCenterYFraction by animateFloatAsState(
        targetValue = if (phase == AwakeningPhase.IDENTITY_REVEAL) 0.36f else 0.43f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "orb_vertical_shift"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        CosmicStarfieldCanvas(showShootingStars = true)

        // Central Starlight Orbits, Neural Constellation Web & Radiant Blue Orb
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val widthPx = constraints.maxWidth.toFloat()
            val heightPx = constraints.maxHeight.toFloat()
            val center = Offset(widthPx * 0.5f, heightPx * orbCenterYFraction)

            Canvas(modifier = Modifier.fillMaxSize()) {
                val baseOrbitW = size.width * 0.86f
                val baseOrbitH = size.width * 0.25f

                // Tilted planetary orbital ellipses (visible on WAIT_TOUCH, WAKING_UP & IDENTITY_REVEAL)
                val orbitAlpha = when (phase) {
                    AwakeningPhase.WAIT_TOUCH -> 0.22f
                    AwakeningPhase.WAKING_UP -> 0.32f
                    AwakeningPhase.IDENTITY_REVEAL -> 0.24f
                    else -> 0.14f
                }
                rotate(degrees = -12f, pivot = center) {
                    drawOval(
                        color = CosmicIceBlue.copy(alpha = orbitAlpha),
                        topLeft = Offset(center.x - baseOrbitW * 0.5f, center.y - baseOrbitH * 0.5f),
                        size = Size(baseOrbitW, baseOrbitH),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
                rotate(degrees = 15f, pivot = center) {
                    drawOval(
                        color = CosmicIceBlue.copy(alpha = orbitAlpha * 0.72f),
                        topLeft = Offset(center.x - baseOrbitW * 0.36f, center.y - baseOrbitH * 0.42f),
                        size = Size(baseOrbitW * 0.72f, baseOrbitH * 0.84f),
                        style = Stroke(width = 0.9.dp.toPx())
                    )
                }

                // Awakening dotted energy burst rings right after tapping the orb (00:08–00:11)
                if (phase == AwakeningPhase.WAKING_UP) {
                    val b = awakeningBurst.value
                    val ringRadius = (26.dp.toPx() + b * 44.dp.toPx())
                    val dotCount = 28
                    for (i in 0 until dotCount) {
                        val a = (i.toFloat() / dotCount) * 2f * PI.toFloat() + b * 0.7f
                        val px = center.x + cos(a) * ringRadius
                        val py = center.y + sin(a) * ringRadius
                        drawCircle(
                            color = CosmicIceBlue.copy(alpha = (1f - b * 0.35f) * 0.8f),
                            radius = 1.6.dp.toPx(),
                            center = Offset(px, py)
                        )
                    }
                }

                // Dense 3D-like Spherical Neural Constellation Web (00:12–00:31)
                val webScale = constellationScale.value
                val webAlpha = constellationAlpha.value
                if (webScale > 0.01f && webAlpha > 0.01f) {
                    val rx = size.width * 0.44f * webScale
                    val ry = size.width * 0.34f * webScale
                    val rotRad = Math.toRadians(slowSpin.toDouble() * 0.35)
                    val cosR = cos(rotRad).toFloat()
                    val sinR = sin(rotRad).toFloat()

                    val projected = neuralNodes.map { node ->
                        val xRot = node.normX * cosR - node.normY * sinR
                        val yRot = node.normX * sinR + node.normY * cosR
                        Offset(center.x + xRot * rx, center.y + yRot * ry)
                    }

                    // Interconnecting crystalline hairline edges
                    neuralEdges.forEach { (aIdx, bIdx) ->
                        val p1 = projected[aIdx]
                        val p2 = projected[bIdx]
                        drawLine(
                            color = Color(0xFF4CA8FF).copy(alpha = 0.28f * webAlpha),
                            start = p1,
                            end = p2,
                            strokeWidth = 0.85.dp.toPx()
                        )
                    }

                    // Luminous ice-blue & golden-amber synaptic nodes
                    neuralNodes.forEachIndexed { idx, node ->
                        val pt = projected[idx]
                        val pulse = 0.6f + 0.4f * sin(twinkleTime + node.phase)
                        if (node.isGold && phase != AwakeningPhase.WAKING_UP) {
                            drawCircle(
                                color = CosmicAmberGold.copy(alpha = 0.35f * pulse * webAlpha),
                                radius = 5.5.dp.toPx() * webScale.coerceAtLeast(0.4f),
                                center = pt
                            )
                            drawCircle(
                                color = Color(0xFFFFD166).copy(alpha = 0.95f * pulse * webAlpha),
                                radius = 2.2.dp.toPx() * webScale.coerceAtLeast(0.4f),
                                center = pt
                            )
                        } else {
                            drawCircle(
                                color = CosmicIceBlue.copy(alpha = (0.55f + 0.4f * pulse) * webAlpha),
                                radius = 1.65.dp.toPx() * webScale.coerceAtLeast(0.4f),
                                center = pt
                            )
                        }
                    }
                }

                // Identity Reveal Double Halo Ring around Orb (00:32–00:38)
                if (phase == AwakeningPhase.IDENTITY_REVEAL) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                CosmicBlueGlow.copy(alpha = 0.22f),
                                Color(0xFF1E5AA8).copy(alpha = 0.14f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = 74.dp.toPx()
                        ),
                        radius = 74.dp.toPx(),
                        center = center
                    )
                    drawCircle(
                        color = CosmicIceBlue.copy(alpha = 0.42f),
                        radius = 52.dp.toPx(),
                        center = center,
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                }

                // Core Radiant Glowing Light Orb
                val orbBaseRadius = when (phase) {
                    AwakeningPhase.WAIT_TOUCH -> 19.dp.toPx() * orbBreath
                    AwakeningPhase.IDENTITY_REVEAL -> 23.dp.toPx() * (0.96f + 0.04f * orbBreath)
                    else -> 22.dp.toPx() * orbBreath
                }

                // Wide outer bloom
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            CosmicBlueGlow.copy(alpha = 0.58f),
                            CosmicBlueGlow.copy(alpha = 0.18f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = orbBaseRadius * 3.4f
                    ),
                    radius = orbBaseRadius * 3.4f,
                    center = center
                )
                // Inner intense electric blue ring
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White,
                            Color(0xFFB5E4FF),
                            CosmicBlueGlow,
                            Color.Transparent
                        ),
                        center = center,
                        radius = orbBaseRadius * 1.45f
                    ),
                    radius = orbBaseRadius * 1.45f,
                    center = center
                )
                // Crisp pure-white hot core
                drawCircle(
                    color = Color.White,
                    radius = orbBaseRadius * 0.46f,
                    center = center
                )
            }

            // Interactive Hit Target on the Glowing Orb ("Roshni ko chhuo")
            if (phase == AwakeningPhase.WAIT_TOUCH) {
                val tapDiameter = 156.dp
                val tapRadiusPx = with(androidx.compose.ui.platform.LocalDensity.current) {
                    (tapDiameter / 2).toPx()
                }
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (center.x - tapRadiusPx).roundToInt(),
                                y = (center.y - tapRadiusPx).roundToInt()
                            )
                        }
                        .size(tapDiameter)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            phase = AwakeningPhase.WAKING_UP
                        }
                        .testTag("touch_light_orb_target")
                )
            }

            // 7 Orbiting Feature Icon Medallions (00:21 - 00:31)
            if (visibleFeatureCount > 0 && featuresDimAlpha > 0.01f) {
                val density = androidx.compose.ui.platform.LocalDensity.current
                val badgeHalfW = with(density) { 46.dp.toPx() }
                val badgeHalfH = with(density) { 38.dp.toPx() }
                val collapseFactor = constellationScale.value.coerceIn(0f, 1f)
                val ringRadiusX = widthPx * 0.34f * collapseFactor
                val ringRadiusY = widthPx * 0.34f * collapseFactor

                ORBIT_FEATURES.forEachIndexed { index, feature ->
                    val revealed = index < visibleFeatureCount
                    val popScale by animateFloatAsState(
                        targetValue = if (revealed) 1f else 0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "feature_pop_$index"
                    )
                    if (popScale > 0.02f) {
                        val rad = Math.toRadians(feature.angleDeg)
                        val fx = center.x + (cos(rad) * ringRadiusX).toFloat()
                        val fy = center.y + (sin(rad) * ringRadiusY).toFloat()

                        Column(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        x = (fx - badgeHalfW).roundToInt(),
                                        y = (fy - badgeHalfH).roundToInt()
                                    )
                                }
                                .width(92.dp)
                                .graphicsLayer {
                                    scaleX = popScale * collapseFactor
                                    scaleY = popScale * collapseFactor
                                    alpha = featuresDimAlpha * popScale
                                },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF0A1629).copy(alpha = 0.88f))
                                    .border(
                                        width = 1.dp,
                                        color = CosmicIceBlue.copy(alpha = 0.45f),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = feature.icon,
                                    contentDescription = feature.label,
                                    tint = Color(0xFFDCEEFF),
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(5.dp))
                            Text(
                                text = feature.label,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.5.sp,
                                color = CosmicTextWhite.copy(alpha = 0.94f),
                                textAlign = TextAlign.Center,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Foreground UI Layer: Top Bar, Subtitle Narrative, Identity Reveal CTA, Bottom 5-Dot Stepper
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            CosmicOnboardingTopBar(
                showSkip = true,
                isMuted = isMuted,
                onSkip = onSkipToKeySetup,
                onToggleMute = onToggleMute
            )

            // Bottom Narrative + Identity Area
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (phase) {
                    AwakeningPhase.WAIT_TOUCH -> {
                        val promptPulse by infinite.animateFloat(
                            initialValue = 0.62f,
                            targetValue = 1f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(1700, easing = FastOutSlowInEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "roshni_prompt_pulse"
                        )
                        Text(
                            text = "Roshni ko chhuo",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 24.sp,
                            color = Color(0xFFD6E9FF).copy(alpha = promptPulse),
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    phase = AwakeningPhase.WAKING_UP
                                }
                                .padding(vertical = 12.dp)
                        )
                        Spacer(modifier = Modifier.height(100.dp))
                    }

                    AwakeningPhase.WAKING_UP -> {
                        WordByWordRevealText(
                            text = "Main... jaag rahi hoon.",
                            wordDelayMs = 360L,
                            textStyle = TextStyle(
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 24.sp,
                                lineHeight = 32.sp,
                                color = Color(0xFFDCEBFF)
                            )
                        )
                        Spacer(modifier = Modifier.height(100.dp))
                    }

                    AwakeningPhase.CONSTELLATION -> {
                        WordByWordRevealText(
                            text = "Tum jo kahoge,\nmain yaad rakhungi.",
                            wordDelayMs = 320L,
                            textStyle = TextStyle(
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 23.sp,
                                lineHeight = 32.sp,
                                color = Color(0xFFDCEBFF)
                            )
                        )
                        Spacer(modifier = Modifier.height(92.dp))
                    }

                    AwakeningPhase.FEATURE_ICONS -> {
                        Spacer(modifier = Modifier.height(132.dp))
                    }

                    AwakeningPhase.ALMOST_THERE -> {
                        WordByWordRevealText(
                            text = "Bas ek kadam\nbaaki hai...",
                            wordDelayMs = 320L,
                            textStyle = TextStyle(
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 23.sp,
                                lineHeight = 32.sp,
                                color = Color(0xFFDCEBFF)
                            )
                        )
                        Spacer(modifier = Modifier.height(92.dp))
                    }

                    AwakeningPhase.IMPLOSION -> {
                        Spacer(modifier = Modifier.height(132.dp))
                    }

                    AwakeningPhase.IDENTITY_REVEAL -> {
                        // Wide letter-spaced "Z a r a" matching "M a y a" in frames 00:32–00:38
                        Text(
                            text = "B r s t i",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 44.sp,
                            letterSpacing = 12.sp,
                            color = CosmicTextWhite,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        WordByWordRevealText(
                            text = "Tumhari AI,\nTumhari awaaz.",
                            wordDelayMs = 280L,
                            textStyle = TextStyle(
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 21.sp,
                                lineHeight = 30.sp,
                                color = Color(0xFF9AC5FF)
                            )
                        )
                        Spacer(modifier = Modifier.height(44.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            androidx.compose.animation.AnimatedVisibility(
                                visible = showIdentityButton,
                                enter = fadeIn(tween(520)),
                                exit = fadeOut(tween(240))
                            ) {
                                Button(
                                    onClick = onContinueToKeySetup,
                                    modifier = Modifier
                                        .fillMaxWidth(0.86f)
                                        .height(54.dp)
                                        .testTag("chalo_shuru_button"),
                                    shape = RoundedCornerShape(28.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CosmicButtonSurface.copy(alpha = 0.82f),
                                        contentColor = CosmicTextWhite
                                    ),
                                    border = BorderStroke(1.dp, CosmicAccentBlue.copy(alpha = 0.58f)),
                                    contentPadding = PaddingValues(horizontal = 24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        tint = CosmicIceBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Chalo, shuru karte hain",
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 15.5.sp,
                                        color = CosmicTextWhite
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(22.dp))
                    }
                }

                // Bottom 5-dot stepper (Dot 1 active in glowing gold)
                CosmicStepDotsIndicator(
                    activeIndex = 0,
                    totalSteps = 5,
                    modifier = Modifier.padding(bottom = 18.dp)
                )
            }
        }
    }
}

private fun buildNeuralConstellationGeometry(): Pair<List<NeuralNode>, List<Pair<Int, Int>>> {
    val rng = Random(42077)
    val nodes = mutableListOf<NeuralNode>()
    val ringCounts = intArrayOf(14, 22, 30, 36, 40, 34)
    val ringRadii = floatArrayOf(0.22f, 0.37f, 0.53f, 0.70f, 0.86f, 0.98f)

    ringCounts.forEachIndexed { ringIdx, count ->
        val baseR = ringRadii[ringIdx]
        val offsetAngle = (ringIdx * 0.31f)
        for (i in 0 until count) {
            val angle = offsetAngle + (i.toFloat() / count) * 2f * PI.toFloat() + (rng.nextFloat() - 0.5f) * 0.14f
            val jitterR = baseR * (0.93f + rng.nextFloat() * 0.14f)
            val isGold = ringIdx in 1..4 && rng.nextFloat() < 0.11f
            nodes.add(
                NeuralNode(
                    normX = cos(angle) * jitterR,
                    normY = sin(angle) * jitterR,
                    ringIndex = ringIdx,
                    isGold = isGold,
                    phase = rng.nextFloat() * 2f * PI.toFloat()
                )
            )
        }
    }

    val edges = mutableListOf<Pair<Int, Int>>()
    val maxDist = 0.255f
    for (i in nodes.indices) {
        var connections = 0
        for (j in (i + 1) until nodes.size) {
            val dx = nodes[i].normX - nodes[j].normX
            val dy = nodes[i].normY - nodes[j].normY
            val dist = sqrt(dx * dx + dy * dy)
            if (dist < maxDist && connections < 4) {
                edges.add(i to j)
                connections++
            }
        }
    }
    return nodes to edges
}
