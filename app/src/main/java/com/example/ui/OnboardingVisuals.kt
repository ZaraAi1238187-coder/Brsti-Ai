package com.example.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.PlusJakartaSansFontFamily
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

val CosmicDeepTop = Color(0xFF02050D)
val CosmicMidNavy = Color(0xFF071326)
val CosmicBottomNavy = Color(0xFF040A16)
val CosmicBlueGlow = Color(0xFF38A3FF)
val CosmicIceBlue = Color(0xFF8EC5FF)
val CosmicAccentBlue = Color(0xFF56A8FF)
val CosmicAmberGold = Color(0xFFF5A623)
val CosmicButtonSurface = Color(0xFF0E1D34)
val CosmicButtonBorder = Color(0xFF3C6394)
val CosmicTextWhite = Color(0xFFF3F8FF)
val CosmicTextMuted = Color(0xFF8EA5C4)

private data class StarSpec(
    val xFrac: Float,
    val yFrac: Float,
    val radiusDp: Float,
    val phase: Float,
    val speed: Float,
    val tint: Color
)

private data class HeartParticle(
    val xFrac: Float,
    val yStartFrac: Float,
    val sizeDp: Float,
    val speed: Float,
    val phase: Float,
    val color: Color
)

@Composable
fun CosmicStarfieldCanvas(
    modifier: Modifier = Modifier,
    showShootingStars: Boolean = true
) {
    val stars = remember {
        val rng = Random(20261215)
        List(230) { idx ->
            val tint = when {
                idx % 19 == 0 -> Color(0xFFFFD89B)
                idx % 5 == 0 -> Color(0xFFB7DCFF)
                else -> Color(0xFFF4F9FF)
            }
            StarSpec(
                xFrac = rng.nextFloat(),
                yFrac = rng.nextFloat(),
                radiusDp = 0.55f + rng.nextFloat() * 1.45f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                speed = 0.8f + rng.nextFloat() * 2.2f,
                tint = tint
            )
        }
    }

    val infinite = rememberInfiniteTransition(label = "cosmic_stars")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "star_twinkle"
    )
    val meteorProgress by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shooting_star"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to CosmicDeepTop,
                    0.48f to CosmicMidNavy,
                    1.0f to CosmicBottomNavy
                )
            )
        )

        // Subtle cosmic nebula bloom in center-bottom
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF0E2950).copy(alpha = 0.34f),
                    Color(0xFF07162E).copy(alpha = 0.12f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.5f, size.height * 0.44f),
                radius = size.maxDimension * 0.58f
            ),
            radius = size.maxDimension * 0.58f,
            center = Offset(size.width * 0.5f, size.height * 0.44f)
        )

        // Twinkling starfield with gentle parallax drift
        stars.forEach { star ->
            val twinkle = 0.28f + 0.72f * (0.5f + 0.5f * sin(phase * star.speed + star.phase))
            val driftY = ((star.yFrac + (phase / (2f * PI.toFloat())) * 0.012f) % 1f) * size.height
            val cx = star.xFrac * size.width
            val r = star.radiusDp.dp.toPx()
            drawCircle(
                color = star.tint.copy(alpha = twinkle.coerceIn(0.12f, 0.96f)),
                radius = r,
                center = Offset(cx, driftY)
            )
            if (star.radiusDp > 1.55f && twinkle > 0.75f) {
                drawCircle(
                    color = star.tint.copy(alpha = (twinkle - 0.55f) * 0.35f),
                    radius = r * 2.8f,
                    center = Offset(cx, driftY)
                )
            }
        }

        // Occasional sleek shooting star streak (matches video frame 00:40)
        if (showShootingStars && meteorProgress < 0.22f) {
            val t = meteorProgress / 0.22f
            val alpha = sin(t * PI).toFloat() * 0.85f
            val headX = size.width * (0.14f + t * 0.28f)
            val headY = size.height * (0.25f - t * 0.09f)
            val tailX = headX - 72.dp.toPx()
            val tailY = headY + 26.dp.toPx()
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(Color.Transparent, Color.White.copy(alpha = alpha)),
                    start = Offset(tailX, tailY),
                    end = Offset(headX, headY)
                ),
                start = Offset(tailX, tailY),
                end = Offset(headX, headY),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = Color.White.copy(alpha = alpha),
                radius = 2.2.dp.toPx(),
                center = Offset(headX, headY)
            )
        }
    }
}

@Composable
fun CosmicOnboardingTopBar(
    showSkip: Boolean,
    isMuted: Boolean,
    onSkip: () -> Unit,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showSkip) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onSkip)
                    .padding(horizontal = 8.dp, vertical = 10.dp)
                    .testTag("onboarding_skip_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Chhodo",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.sp,
                    color = CosmicTextMuted.copy(alpha = 0.82f)
                )
            }
        } else {
            Spacer(modifier = Modifier.width(48.dp))
        }

        IconButton(
            onClick = onToggleMute,
            modifier = Modifier
                .size(48.dp)
                .testTag("onboarding_audio_toggle")
        ) {
            Icon(
                imageVector = if (isMuted) {
                    Icons.AutoMirrored.Rounded.VolumeOff
                } else {
                    Icons.AutoMirrored.Rounded.VolumeUp
                },
                contentDescription = if (isMuted) "आवाज़ चालू करें" else "आवाज़ बंद करें",
                tint = CosmicAccentBlue,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
fun CosmicStepDotsIndicator(
    activeIndex: Int,
    totalSteps: Int = 5,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        for (i in 0 until totalSteps) {
            val isActive = i == activeIndex
            val isCompleted = i < activeIndex
            Box(
                modifier = Modifier.size(16.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isActive) {
                    Canvas(modifier = Modifier.size(16.dp)) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    CosmicAmberGold.copy(alpha = 0.65f),
                                    Color.Transparent
                                )
                            ),
                            radius = size.minDimension * 0.5f
                        )
                        drawCircle(
                            color = CosmicAmberGold,
                            radius = 4.dp.toPx()
                        )
                    }
                } else {
                    Canvas(modifier = Modifier.size(10.dp)) {
                        drawCircle(
                            color = if (isCompleted) {
                                CosmicAccentBlue.copy(alpha = 0.72f)
                            } else {
                                Color(0xFF475B78).copy(alpha = 0.72f)
                            },
                            radius = 3.2.dp.toPx()
                        )
                    }
                }
            }
            if (i < totalSteps - 1) {
                Box(
                    modifier = Modifier
                        .width(18.dp)
                        .height(1.3.dp)
                        .background(
                            if (i < activeIndex) {
                                CosmicAccentBlue.copy(alpha = 0.55f)
                            } else {
                                Color(0xFF334763).copy(alpha = 0.6f)
                            }
                        )
                )
            }
        }
    }
}

@Composable
fun WordByWordRevealText(
    text: String,
    highlightedPhrases: List<String> = emptyList(),
    highlightColor: Color = CosmicAccentBlue,
    wordDelayMs: Long = 220L,
    textStyle: TextStyle,
    textAlign: TextAlign = TextAlign.Center,
    modifier: Modifier = Modifier
) {
    val tokens = remember(text) {
        val out = mutableListOf<String>()
        val sb = StringBuilder()
        text.forEach { ch ->
            if (ch == ' ' || ch == '\n') {
                if (sb.isNotEmpty()) {
                    out.add(sb.toString())
                    sb.clear()
                }
                out.add(ch.toString())
            } else {
                sb.append(ch)
            }
        }
        if (sb.isNotEmpty()) out.add(sb.toString())
        out
    }

    val wordTokenIndices = remember(tokens) {
        tokens.mapIndexedNotNull { idx, tok -> if (tok.isNotBlank()) idx else null }
    }

    var revealedWords by remember(text) { mutableIntStateOf(0) }

    LaunchedEffect(text) {
        revealedWords = 0
        for (count in 1..wordTokenIndices.size) {
            revealedWords = count
            delay(wordDelayMs)
        }
    }

    val visibleEndIndex = if (revealedWords == 0) {
        -1
    } else {
        wordTokenIndices[(revealedWords - 1).coerceAtMost(wordTokenIndices.lastIndex)]
    }

    val styledText: AnnotatedString = remember(text, visibleEndIndex, highlightedPhrases) {
        buildAnnotatedString {
            append(text)
            // Apply base highlight spans first
            highlightedPhrases.forEach { phrase ->
                var start = text.indexOf(phrase)
                while (start >= 0) {
                    addStyle(
                        style = SpanStyle(color = highlightColor),
                        start = start,
                        end = start + phrase.length
                    )
                    start = text.indexOf(phrase, start + phrase.length)
                }
            }
            // Hide unrevealed words smoothly while keeping layout stable (no text jumping!)
            var cursor = 0
            tokens.forEachIndexed { idx, tok ->
                val end = cursor + tok.length
                if (idx > visibleEndIndex) {
                    addStyle(
                        style = SpanStyle(color = Color.Transparent),
                        start = cursor,
                        end = end
                    )
                } else if (idx == visibleEndIndex && tok.isNotBlank()) {
                    // Slight luminous entrance softness on the most recent word
                    addStyle(
                        style = SpanStyle(color = textStyle.color.copy(alpha = 0.88f)),
                        start = cursor,
                        end = end
                    )
                }
                cursor = end
            }
        }
    }

    Text(
        text = styledText,
        style = textStyle,
        textAlign = textAlign,
        modifier = modifier
    )
}

/**
 * High-graphics opening character Loading Screen displaying the user's Zara character
 * full-screen with soft glowing hearts, Zara Ai title, and animated 0%-100% loading bar
 * before smoothly entering the cosmic awakening flow.
 */
@Composable
fun ZaraDreamyCharacterSplash(
    customCharacterPath: String?,
    loadingProgress: Float = 1f,
    modifier: Modifier = Modifier
) {
    val particles = remember {
        val rng = Random(991122)
        List(16) { i ->
            HeartParticle(
                xFrac = 0.10f + rng.nextFloat() * 0.80f,
                yStartFrac = 0.14f + rng.nextFloat() * 0.56f,
                sizeDp = 12f + rng.nextFloat() * 14f,
                speed = 0.04f + rng.nextFloat() * 0.06f,
                phase = rng.nextFloat(),
                color = if (i % 2 == 0) Color(0xFFD98BFF) else Color(0xFFFF7EB6)
            )
        }
    }

    val infinite = rememberInfiniteTransition(label = "splash_hearts")
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "heart_drift"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0B0A14))
    ) {
        val splashRig = rememberZaraLiveRigAssets()
        val splashRenderer = remember { ZaraLive2DRigRenderer() }
        val splashTime = drift * 3.6f
        val waveOsc = sin(splashTime * 6.4f)
        val breathSplash = 0.5f + 0.5f * sin(splashTime * 2.4f)
        val splashBlink = if ((splashTime % 3.0f) in 1.45f..1.62f) 0f else 1f
        val splashPose = ZaraRigPose(
            timeSec = splashTime,
            breath = breathSplash,
            torsoTiltDeg = sin(splashTime * 1.5f) * 2.0f,
            torsoShiftX = sin(splashTime * 1.5f) * 0.16f,
            headRollDeg = -3.8f + waveOsc * 1.8f,
            headYaw = sin(splashTime * 1.3f) * 0.20f,
            headPitch = -0.05f,
            hairSway = sin(splashTime * 2.1f) * 0.28f,
            eyeOpen = splashBlink,
            mouthOpen = 0.08f + 0.05f * breathSplash,
            mouthRound = 0.18f,
            smileCurve = 0.85f,
            blushIntensity = 0.40f,
            activePoseKey = ZaraRigPose.POSE_PLAYFUL,
            prevPoseKey = ZaraRigPose.POSE_PLAYFUL,
            poseBlend = 1f,
            auraColor = Color(0xFFD98BFF)
        )

        if (true) {

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF140B2E), Color(0xFF2B1354), Color(0xFF0A0D1A))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFEC4899).copy(alpha = 0.42f),
                                Color(0xFF8B5CF6).copy(alpha = 0.26f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.39f),
                            radius = size.width * 0.72f
                        ),
                        radius = size.width * 0.72f,
                        center = Offset(size.width * 0.5f, size.height * 0.39f)
                    )
                }

                // Always visible from 0% load — zero blank frame! Shows full chest-to-head portrait of Zara
                val breathPx = (sin(splashTime * 2.2f) * 6f).dp
                Box(
                    modifier = Modifier
                        .padding(bottom = 86.dp)
                        .size(286.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color(0xFF5B21B6), Color(0xFF1E1038))
                            )
                        )
                        .padding(5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_zara_chest_portrait),
                        contentDescription = "Brsti Ai Official Portrait",
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }
            }
        }

        // Dreamy dark-violet vignette + crisp bottom fade so loading bar & title pop cleanly
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0xFF140F28).copy(alpha = 0.28f),
                            0.52f to Color(0xFF141126).copy(alpha = 0.16f),
                            0.74f to Color(0xFF0A0D1A).copy(alpha = 0.82f),
                            1.0f to Color(0xFF040814).copy(alpha = 0.97f)
                        )
                    )
                )
        )

        // Floating glowing outlined hearts & soft sparkles
        Canvas(modifier = Modifier.fillMaxSize()) {
            particles.forEach { p ->
                val t = (drift + p.phase) % 1f
                val cx = p.xFrac * size.width + sin(t * 2f * PI.toFloat()) * 8.dp.toPx()
                val cy = (p.yStartFrac - t * p.speed * 2.2f) * size.height
                val alpha = sin(t * PI).toFloat().coerceIn(0f, 0.82f)
                val s = p.sizeDp.dp.toPx() * 0.5f

                val heartPath = Path().apply {
                    moveTo(cx, cy + s * 0.65f)
                    cubicTo(cx - s * 1.15f, cy - s * 0.1f, cx - s * 0.75f, cy - s * 1.15f, cx, cy - s * 0.4f)
                    cubicTo(cx + s * 0.75f, cy - s * 1.15f, cx + s * 1.15f, cy - s * 0.1f, cx, cy + s * 0.65f)
                    close()
                }
                drawPath(
                    path = heartPath,
                    color = p.color.copy(alpha = alpha),
                    style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        // Bottom High-Graphics Loading Bar & Branding
        androidx.compose.foundation.layout.Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 32.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "B R S T I   A I",
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                letterSpacing = 5.sp,
                color = CosmicTextWhite
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Loading... ${(loadingProgress * 100).toInt().coerceIn(0, 100)}%",
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp,
                color = CosmicIceBlue
            )
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1A2942).copy(alpha = 0.85f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(loadingProgress.coerceIn(0.04f, 1f))
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF9B5CFF), CosmicAccentBlue, Color(0xFF67E8F9))
                            )
                        )
                )
            }
        }
    }
}

private data class BackdropNeuralNode(
    val normX: Float,
    val normY: Float,
    val isGold: Boolean,
    val phase: Float
)

/**
 * Shared cosmic starfield + softly glowing ambient neural constellation sphere
 * used behind Steps 3, 4, and 5 (matching frames 00:07–01:17 of the second video).
 */
@Composable
fun CosmicNeuralWebBackdrop(
    modifier: Modifier = Modifier,
    centerYFraction: Float = 0.42f,
    webAlpha: Float = 0.62f,
    showCoreOrb: Boolean = false
) {
    val (nodes, edges) = remember {
        val rng = Random(77420)
        val pts = mutableListOf<BackdropNeuralNode>()
        val ringCounts = intArrayOf(12, 20, 28, 34, 38)
        val ringRadii = floatArrayOf(0.24f, 0.42f, 0.60f, 0.78f, 0.96f)
        ringCounts.forEachIndexed { rIdx, count ->
            val baseR = ringRadii[rIdx]
            val offsetA = rIdx * 0.37f
            for (i in 0 until count) {
                val a = offsetA + (i.toFloat() / count) * 2f * PI.toFloat() + (rng.nextFloat() - 0.5f) * 0.14f
                val r = baseR * (0.93f + rng.nextFloat() * 0.14f)
                pts.add(
                    BackdropNeuralNode(
                        normX = cos(a) * r,
                        normY = sin(a) * r,
                        isGold = rIdx in 1..3 && rng.nextFloat() < 0.08f,
                        phase = rng.nextFloat() * 2f * PI.toFloat()
                    )
                )
            }
        }
        val edgeList = mutableListOf<Pair<Int, Int>>()
        for (i in pts.indices) {
            var count = 0
            for (j in (i + 1) until pts.size) {
                val dx = pts[i].normX - pts[j].normX
                val dy = pts[i].normY - pts[j].normY
                if (kotlin.math.sqrt(dx * dx + dy * dy) < 0.27f && count < 4) {
                    edgeList.add(i to j)
                    count++
                }
            }
        }
        pts to edgeList
    }

    val infinite = rememberInfiniteTransition(label = "ambient_neural_web")
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 56000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambient_spin"
    )
    val twinkle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambient_twinkle"
    )

    Box(modifier = modifier.fillMaxSize()) {
        CosmicStarfieldCanvas(showShootingStars = true)

        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * centerYFraction)
            val rx = size.width * 0.45f
            val ry = size.width * 0.35f
            val rad = Math.toRadians(spin.toDouble() * 0.3)
            val cosR = cos(rad).toFloat()
            val sinR = sin(rad).toFloat()

            val projected = nodes.map { n ->
                val xr = n.normX * cosR - n.normY * sinR
                val yr = n.normX * sinR + n.normY * cosR
                Offset(center.x + xr * rx, center.y + yr * ry)
            }

            edges.forEach { (a, b) ->
                drawLine(
                    color = Color(0xFF4CA8FF).copy(alpha = 0.22f * webAlpha),
                    start = projected[a],
                    end = projected[b],
                    strokeWidth = 0.8.dp.toPx()
                )
            }

            nodes.forEachIndexed { idx, node ->
                val p = projected[idx]
                val pulse = 0.6f + 0.4f * sin(twinkle + node.phase)
                val dotColor = if (node.isGold) Color(0xFFFFD166) else CosmicIceBlue
                drawCircle(
                    color = dotColor.copy(alpha = (0.45f + 0.45f * pulse) * webAlpha),
                    radius = if (node.isGold) 2.dp.toPx() else 1.5.dp.toPx(),
                    center = p
                )
            }

            if (showCoreOrb) {
                val baseOrbitW = size.width * 0.84f
                val baseOrbitH = size.width * 0.24f
                rotate(degrees = -12f, pivot = center) {
                    drawOval(
                        color = CosmicIceBlue.copy(alpha = 0.24f),
                        topLeft = Offset(center.x - baseOrbitW * 0.5f, center.y - baseOrbitH * 0.5f),
                        size = androidx.compose.ui.geometry.Size(baseOrbitW, baseOrbitH),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
                val orbR = 18.dp.toPx()
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            CosmicBlueGlow.copy(alpha = 0.55f),
                            CosmicBlueGlow.copy(alpha = 0.16f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = orbR * 3.4f
                    ),
                    radius = orbR * 3.4f,
                    center = center
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, Color(0xFFB5E4FF), CosmicBlueGlow, Color.Transparent),
                        center = center,
                        radius = orbR * 1.4f
                    ),
                    radius = orbR * 1.4f,
                    center = center
                )
                drawCircle(color = Color.White, radius = orbR * 0.44f, center = center)
            }
        }
    }
}
