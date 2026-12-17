package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ZaraLiveVoiceSync
import com.example.ui.theme.PlusJakartaSansFontFamily
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

enum class ZaraCharacterMood(val label: String) {
    IDLE("Idle"),
    WAVE_HELLO("Wave"),
    PLAYFUL_POINT("Playful"),
    SHY_SMILE("Shy"),
    LOVE_HEART("Love"),
    SLEEPING("Sleep")
}

private class LiveRigStateHolder {
    var pose: ZaraRigPose = ZaraRigPose()
    var lookTargetX: Float = 0f
    var lookTargetY: Float = 0f
    var isTouching: Boolean = false
}

/**
 * Locked Seamless 2.5D Animated Character Stage (User's Exact Character Model):
 * - Permanently locked to the user's exact character model (ZERO broken neck/arm joints,
 *   and custom photo replacement is disabled as requested).
 * - Automatic Wake-on-Call / Auto-Sleep Standby:
 *   When idle for 18 seconds (or when Voice is OFF), Zara curls into her peaceful
 *   sleeping pose until called by name ("Zara") or tapped/spoken to!
 * - Zero-recomposition 33fps Draw-Phase physics loop: smooth breathing, waist sway,
 *   3D head parallax, dupatta breeze, real-time blinking eyelids, live 5-viseme lip-sync,
 *   and smooth crossfades between expressive poses.
 */
@Composable
fun ZaraAnimatedCharacterStage(
    palette: ZaraHomePalette,
    @Suppress("UNUSED_PARAMETER") customCharacterPath: String?,
    voiceActive: Boolean,
    isSpeaking: Boolean,
    isListening: Boolean,
    isGenerating: Boolean,
    girlfriendMode: Boolean,
    autonomousEnabled: Boolean,
    languageCode: String,
    onToggleVoiceActive: (Boolean) -> Unit,
    onSpeakReaction: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rigAssets = rememberZaraLiveRigAssets()
    val renderer = remember { ZaraLive2DRigRenderer() }
    val rigHolder = remember { LiveRigStateHolder() }

    val liveSpeakingBus by ZaraLiveVoiceSync.isSpeakingLive.collectAsState()
    val liveVisemeOpen by ZaraLiveVoiceSync.visemeOpen.collectAsState()
    val liveVisemeRound by ZaraLiveVoiceSync.visemeRound.collectAsState()
    val liveVisemeTick by ZaraLiveVoiceSync.pulseTick.collectAsState()
    val wakeEventTick by ZaraLiveVoiceSync.wakeEventTick.collectAsState()

    val effectiveSpeaking = isSpeaking || liveSpeakingBus

    var activeMood by remember {
        mutableStateOf(if (voiceActive) ZaraCharacterMood.WAVE_HELLO else ZaraCharacterMood.SLEEPING)
    }
    var interactionTick by remember { mutableIntStateOf(0) }

    // Draw-phase-only frame counter (ONLY read inside Canvas { ... }, NEVER in Composable body!)
    val drawTick = remember { mutableLongStateOf(0L) }

    val latestVoiceActive by rememberUpdatedState(voiceActive)
    val latestSpeaking by rememberUpdatedState(effectiveSpeaking)
    val latestListening by rememberUpdatedState(isListening)
    val latestMood by rememberUpdatedState(activeMood)
    val latestGfMode by rememberUpdatedState(girlfriendMode)
    val latestAuraColor by rememberUpdatedState(palette.secondaryGlow)
    val latestVisemeOpen by rememberUpdatedState(liveVisemeOpen)
    val latestVisemeRound by rememberUpdatedState(liveVisemeRound)
    val latestVisemeTick by rememberUpdatedState(liveVisemeTick)

    // Wake up immediately whenever Voice is switched ON or user calls "Zara"
    LaunchedEffect(voiceActive, wakeEventTick) {
        if (!voiceActive) {
            activeMood = ZaraCharacterMood.SLEEPING
        } else {
            activeMood = ZaraCharacterMood.WAVE_HELLO
            delay(2800L)
            if (voiceActive && activeMood == ZaraCharacterMood.WAVE_HELLO) {
                activeMood = ZaraCharacterMood.IDLE
            }
        }
    }

    // Wake up automatically on speech/listening/generating
    LaunchedEffect(effectiveSpeaking, isListening, isGenerating) {
        if ((effectiveSpeaking || isListening || isGenerating) &&
            activeMood == ZaraCharacterMood.SLEEPING &&
            voiceActive
        ) {
            activeMood = ZaraCharacterMood.IDLE
        }
    }

    // Auto-Sleep Standby & Expressive Choreography:
    // Shows 2 cute living poses while awake, then drifts peacefully to SLEEP standby after ~18s
    // of quiet until the user calls "Zara", taps Zara, or uses Voice/Chat!
    LaunchedEffect(
        autonomousEnabled,
        voiceActive,
        girlfriendMode,
        interactionTick,
        effectiveSpeaking,
        isListening,
        isGenerating,
        wakeEventTick
    ) {
        if (!voiceActive) {
            activeMood = ZaraCharacterMood.SLEEPING
            return@LaunchedEffect
        }
        if (effectiveSpeaking || isListening || isGenerating) {
            if (activeMood == ZaraCharacterMood.SLEEPING) {
                activeMood = ZaraCharacterMood.IDLE
            }
            return@LaunchedEffect
        }

        if (autonomousEnabled) {
            val quickSequence = if (girlfriendMode) {
                listOf(
                    ZaraCharacterMood.IDLE to 4200L,
                    ZaraCharacterMood.LOVE_HEART to 4400L,
                    ZaraCharacterMood.SHY_SMILE to 3800L,
                    ZaraCharacterMood.IDLE to 4500L
                )
            } else {
                listOf(
                    ZaraCharacterMood.IDLE to 4600L,
                    ZaraCharacterMood.PLAYFUL_POINT to 4200L,
                    ZaraCharacterMood.LOVE_HEART to 4000L,
                    ZaraCharacterMood.IDLE to 4600L
                )
            }
            for ((poseMood, waitMs) in quickSequence) {
                if (!latestVoiceActive || latestSpeaking || latestListening || isGenerating) return@LaunchedEffect
                activeMood = poseMood
                delay(waitMs)
            }
        } else {
            delay(16_000L)
        }

        // No call or interaction for ~18s -> gently enter peaceful Sleep Standby waiting for "Zara"!
        if (latestVoiceActive && !latestSpeaking && !latestListening && !isGenerating) {
            activeMood = ZaraCharacterMood.SLEEPING
        }
    }

    // Lightweight, Zero-Recomposition 33fps Draw-Phase Physics & Crossfade Loop
    LaunchedEffect(Unit) {
        val rng = Random(4207)
        val dt = 0.030f
        var elapsed = 0f

        var hRoll = 0f; var hYaw = 0f; var hPitch = 0f
        var tTilt = 0f; var tShift = 0f; var tYaw = 0f
        var gX = 0f; var gY = 0f
        var mOpen = 0f; var mRound = 0.2f; var blush = 0.20f; var hGlow = 0f

        var hairPos = 0f
        var hairVel = 0f
        var prevHeadX = 0f

        var nextBlinkAt = 1.6f
        var blinkPhase = 0f
        var doubleBlinkPending = false

        var nextGlanceAt = 2.6f
        var idleGlanceX = 0f
        var idleGlanceY = 0f

        var currentPoseKey = ZaraRigPose.POSE_IDLE
        var prevPoseKey = ZaraRigPose.POSE_IDLE
        var poseBlend = 1f

        while (true) {
            delay(30L)
            elapsed += dt

            val sleeping = !latestVoiceActive || latestMood == ZaraCharacterMood.SLEEPING
            val speakingNow = latestSpeaking && !sleeping
            val mood = if (sleeping) ZaraCharacterMood.SLEEPING else latestMood

            val targetPoseKey = when {
                sleeping -> ZaraRigPose.POSE_SLEEP
                speakingNow -> ZaraRigPose.POSE_PLAYFUL
                latestListening -> ZaraRigPose.POSE_IDLE
                mood == ZaraCharacterMood.LOVE_HEART -> ZaraRigPose.POSE_HEART
                mood == ZaraCharacterMood.SHY_SMILE -> ZaraRigPose.POSE_SHY
                mood == ZaraCharacterMood.PLAYFUL_POINT || mood == ZaraCharacterMood.WAVE_HELLO -> ZaraRigPose.POSE_PLAYFUL
                else -> ZaraRigPose.POSE_IDLE
            }

            if (targetPoseKey != currentPoseKey) {
                prevPoseKey = currentPoseKey
                currentPoseKey = targetPoseKey
                poseBlend = 0f
            } else if (poseBlend < 1f) {
                poseBlend = (poseBlend + dt * 3.4f).coerceAtMost(1f)
            }

            val breathSpeed = if (sleeping) 1.45f else if (speakingNow) 2.75f else 2.15f
            val breath = 0.5f + 0.5f * sin(elapsed * breathSpeed)
            val gentleSway = sin(elapsed * 1.15f)

            var tgtHRoll = gentleSway * 2.8f
            var tgtHYaw = sin(elapsed * 0.72f) * 0.24f
            var tgtHPitch = sin(elapsed * 1.05f) * 0.12f - breath * 0.06f
            var tgtTTilt = gentleSway * 1.7f
            var tgtTShift = gentleSway * 0.24f
            var tgtTYaw = sin(elapsed * 0.70f) * 0.20f

            var tgtBlush = if (latestGfMode) 0.44f else 0.18f
            var tgtHeartGlow = 0f
            var happyClosed = false

            when {
                sleeping -> {
                    tgtHRoll = -3.2f + sin(elapsed * 0.75f) * 1.1f
                    tgtHYaw = -0.10f
                    tgtHPitch = 0.16f + breath * 0.05f
                    tgtTTilt = -1.6f + sin(elapsed * 0.75f) * 0.7f
                    tgtTShift = -0.08f
                    tgtBlush = 0.24f
                }

                speakingNow -> {
                    val talkWave2 = sin(elapsed * 2.9f + 1.0f)
                    tgtHRoll = talkWave2 * 4.5f
                    tgtHYaw = sin(elapsed * 1.7f) * 0.32f
                    tgtHPitch = -0.05f + abs(sin(elapsed * 4.1f)) * 0.20f
                    tgtTTilt = talkWave2 * 2.2f
                    tgtTShift = talkWave2 * 0.20f
                    tgtBlush = if (latestGfMode) 0.48f else 0.24f
                }

                latestListening -> {
                    tgtHRoll = 5.2f + gentleSway * 1.4f
                    tgtHYaw = 0.18f
                    tgtHPitch = -0.12f
                    tgtTTilt = 2.0f
                    tgtBlush = 0.26f
                }

                mood == ZaraCharacterMood.WAVE_HELLO -> {
                    val waveOsc = sin(elapsed * 5.2f)
                    tgtHRoll = -4.2f + waveOsc * 2.2f
                    tgtHYaw = 0.14f
                    tgtHPitch = -0.08f
                    tgtTTilt = -1.8f + waveOsc * 0.9f
                    tgtBlush = 0.32f
                }

                mood == ZaraCharacterMood.PLAYFUL_POINT -> {
                    val bounce = sin(elapsed * 3.6f)
                    tgtHRoll = 4.8f + bounce * 1.6f
                    tgtHYaw = -0.22f
                    tgtHPitch = -0.06f
                    tgtTTilt = 2.0f
                    tgtBlush = 0.28f
                }

                mood == ZaraCharacterMood.LOVE_HEART -> {
                    val pulse = sin(elapsed * 3.4f)
                    tgtHRoll = -3.4f + gentleSway * 2.0f
                    tgtHYaw = gentleSway * 0.16f
                    tgtHPitch = -0.05f
                    tgtTTilt = gentleSway * 1.6f
                    tgtBlush = 0.52f
                    tgtHeartGlow = 0.84f + pulse * 0.14f
                }

                mood == ZaraCharacterMood.SHY_SMILE -> {
                    val giggle = sin(elapsed * 3.6f)
                    tgtHRoll = giggle * 4.8f
                    tgtHYaw = giggle * 0.20f
                    tgtHPitch = 0.10f
                    tgtTTilt = giggle * 1.8f
                    tgtBlush = 0.68f
                    happyClosed = true
                }
            }

            if (rigHolder.isTouching && !sleeping) {
                tgtHYaw = rigHolder.lookTargetX * 0.75f
                tgtHPitch = rigHolder.lookTargetY * 0.55f
                tgtHRoll = rigHolder.lookTargetX * 5.5f
            }

            if (elapsed >= nextGlanceAt) {
                nextGlanceAt = elapsed + 2.3f + rng.nextFloat() * 2.6f
                if (rng.nextFloat() < 0.45f) {
                    idleGlanceX = 0f
                    idleGlanceY = 0f
                } else {
                    idleGlanceX = (rng.nextFloat() - 0.5f) * 1.0f
                    idleGlanceY = (rng.nextFloat() - 0.5f) * 0.5f
                }
            }
            val tgtGazeX = when {
                sleeping -> 0f
                rigHolder.isTouching -> rigHolder.lookTargetX
                speakingNow -> sin(elapsed * 1.5f) * 0.20f
                else -> idleGlanceX
            }
            val tgtGazeY = when {
                sleeping -> 0.35f
                rigHolder.isTouching -> rigHolder.lookTargetY
                else -> idleGlanceY
            }

            // Natural Eye Blinking State Machine
            var eyeOpenNow = 1f
            if (sleeping || happyClosed) {
                eyeOpenNow = 0f
            } else {
                if (blinkPhase > 0f) {
                    blinkPhase += dt / 0.17f
                    if (blinkPhase >= 1f) {
                        blinkPhase = 0f
                        if (doubleBlinkPending) {
                            doubleBlinkPending = false
                            nextBlinkAt = elapsed + 0.12f
                        } else {
                            nextBlinkAt = elapsed + 2.4f + rng.nextFloat() * 2.4f
                        }
                    } else {
                        eyeOpenNow = when {
                            blinkPhase < 0.42f -> 1f - (blinkPhase / 0.42f)
                            blinkPhase < 0.56f -> 0f
                            else -> ((blinkPhase - 0.56f) / 0.44f).coerceIn(0f, 1f)
                        }
                    }
                } else if (elapsed >= nextBlinkAt) {
                    blinkPhase = 0.01f
                    doubleBlinkPending = rng.nextFloat() < 0.24f
                }
            }

            // Real-Time 5-Viseme Lip-Sync Mouth Envelope synced with TTS / ElevenLabs!
            var tgtMouthOpen = 0f
            var tgtMouthRound = 0.22f
            if (speakingNow) {
                val msSinceWord = System.currentTimeMillis() - latestVisemeTick
                val wordBoost = if (msSinceWord in 0..280) 1f - (msSinceWord / 280f) * 0.30f else 0.74f
                val syl1 = abs(sin(elapsed * 18.0f))
                val syl2 = abs(sin(elapsed * 11.2f + 0.8f))
                val phraseGate = (0.35f + 0.65f * sin(elapsed * 3.3f)).coerceIn(0.18f, 1f)
                val baseViseme = if (latestVisemeOpen > 0.05f) latestVisemeOpen else 0.78f
                tgtMouthOpen = (baseViseme * (0.28f + 0.72f * (syl1 * 0.65f + syl2 * 0.35f)) * phraseGate * wordBoost)
                    .coerceIn(0.08f, 0.94f)
                tgtMouthRound = if (msSinceWord in 0..320) {
                    latestVisemeRound
                } else {
                    (0.16f + 0.62f * (0.5f + 0.5f * sin(elapsed * 7.5f + 1.3f))).coerceIn(0.12f, 0.84f)
                }
            } else if (mood == ZaraCharacterMood.WAVE_HELLO || mood == ZaraCharacterMood.LOVE_HEART) {
                tgtMouthOpen = 0.06f + breath * 0.03f
                tgtMouthRound = 0.14f
            }

            val headLerp = (dt * 6.2f).coerceIn(0f, 1f)
            val mouthLerp = (dt * 20f).coerceIn(0f, 1f)
            val gazeLerp = (dt * 9.0f).coerceIn(0f, 1f)

            hRoll += (tgtHRoll - hRoll) * headLerp
            hYaw += (tgtHYaw - hYaw) * headLerp
            hPitch += (tgtHPitch - hPitch) * headLerp
            tTilt += (tgtTTilt - tTilt) * (dt * 4.6f).coerceIn(0f, 1f)
            tShift += (tgtTShift - tShift) * (dt * 4.4f).coerceIn(0f, 1f)
            tYaw += (tgtTYaw - tYaw) * (dt * 4.4f).coerceIn(0f, 1f)

            gX += (tgtGazeX - gX) * gazeLerp
            gY += (tgtGazeY - gY) * gazeLerp
            mOpen += (tgtMouthOpen - mOpen) * mouthLerp
            mRound += (tgtMouthRound - mRound) * (dt * 12f).coerceIn(0f, 1f)
            blush += (tgtBlush - blush) * (dt * 4.5f).coerceIn(0f, 1f)
            hGlow += (tgtHeartGlow - hGlow) * (dt * 5.0f).coerceIn(0f, 1f)

            val curHeadX = hRoll * 0.04f + hYaw * 0.8f + tShift * 0.6f
            val headAccelInput = (curHeadX - prevHeadX) / dt
            prevHeadX = curHeadX
            val springForce = -24f * hairPos - 4.6f * hairVel - headAccelInput.coerceIn(-7f, 7f) * 0.36f
            hairVel += springForce * dt
            hairPos = (hairPos + hairVel * dt).coerceIn(-1f, 1f)

            rigHolder.pose = ZaraRigPose(
                timeSec = elapsed,
                breath = breath,
                torsoTiltDeg = tTilt,
                torsoShiftX = tShift,
                torsoYaw = tYaw,
                headRollDeg = hRoll,
                headYaw = hYaw,
                headPitch = hPitch,
                hairSway = hairPos,
                eyeOpen = eyeOpenNow,
                happyClosedEyes = happyClosed,
                sleepingEyes = sleeping,
                gazeX = gX,
                gazeY = gY,
                mouthOpen = mOpen,
                mouthRound = mRound,
                smileCurve = if (happyClosed || mood == ZaraCharacterMood.WAVE_HELLO || mood == ZaraCharacterMood.LOVE_HEART) 0.85f else 0.35f,
                blushIntensity = blush,
                activePoseKey = currentPoseKey,
                prevPoseKey = prevPoseKey,
                poseBlend = poseBlend,
                heartGlow = hGlow,
                auraColor = latestAuraColor
            )
            drawTick.longValue = drawTick.longValue + 1L
        }
    }

    Box(
        modifier = modifier
            .pointerInput(voiceActive, effectiveSpeaking, activeMood, girlfriendMode, languageCode) {
                detectTapGestures { offset ->
                    interactionTick++
                    rigHolder.lookTargetX = ((offset.x / size.width.coerceAtLeast(1)) * 2f - 1f).coerceIn(-1f, 1f)
                    rigHolder.lookTargetY = ((offset.y / size.height.coerceAtLeast(1)) * 2f - 1f).coerceIn(-1f, 1f)

                    if (effectiveSpeaking) {
                        onStopSpeaking()
                    } else if (!voiceActive || activeMood == ZaraCharacterMood.SLEEPING) {
                        if (!voiceActive) onToggleVoiceActive(true)
                        activeMood = ZaraCharacterMood.WAVE_HELLO
                        val wakeLine = when (languageCode) {
                            "bn" -> if (girlfriendMode) "হাই জান! আমি জেগে গেছি, বলো কী করব?" else "হ্যালো! আমি বৃষ্টি, বলো কী সাহায্য করব?"
                            "en" -> if (girlfriendMode) "Hey baby! I'm awake now!" else "Hi! I'm awake and ready!"
                            else -> if (girlfriendMode) "हाय जान! मैं जाग गई हूँ, बताओ क्या करें?" else "हाय! मैं बृष्टि हूँ, बताओ कैसे मदद करूँ?"
                        }
                        onSpeakReaction(wakeLine)
                    } else {
                        val next = when (activeMood) {
                            ZaraCharacterMood.IDLE -> ZaraCharacterMood.WAVE_HELLO
                            ZaraCharacterMood.WAVE_HELLO -> ZaraCharacterMood.PLAYFUL_POINT
                            ZaraCharacterMood.PLAYFUL_POINT -> ZaraCharacterMood.SHY_SMILE
                            ZaraCharacterMood.SHY_SMILE -> ZaraCharacterMood.LOVE_HEART
                            else -> ZaraCharacterMood.IDLE
                        }
                        activeMood = next
                        val line = when (next) {
                            ZaraCharacterMood.WAVE_HELLO -> when (languageCode) {
                                "bn" -> "হাই! আমি তোমার সাথে কথা বলতে একদম রেডি!"
                                "en" -> "Hey there! I'm always here for you!"
                                else -> "हाय! मैं तुमसे बात करने के लिए बिल्कुल तैयार हूँ!"
                            }
                            ZaraCharacterMood.PLAYFUL_POINT -> when (languageCode) {
                                "bn" -> "শোনো তো! আমার একটা দারুণ আইডিয়া আছে।"
                                "en" -> "Hey listen! Ask me anything anytime!"
                                else -> "सुनो ना! मुझसे कुछ भी पूछो, मैं अभी जवाब दूँगी।"
                            }
                            ZaraCharacterMood.SHY_SMILE -> when (languageCode) {
                                "bn" -> "হিহি, তুমি আমাকে লজ্জা দিচ্ছো!"
                                "en" -> "Hehe, you're making me blush!"
                                else -> "हीही, तुम मुझे शर्मा रहे हो!"
                            }
                            ZaraCharacterMood.LOVE_HEART -> when (languageCode) {
                                "bn" -> "এই সুন্দর হার্টটা শুধু তোমার জন্য!"
                                "en" -> "Sending you a sweet little heart!"
                                else -> "ये प्यारा सा दिल सिर्फ़ तुम्हारे लिए है!"
                            }
                            else -> ""
                        }
                        if (line.isNotBlank()) onSpeakReaction(line)
                    }
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        rigHolder.isTouching = true
                        rigHolder.lookTargetX = ((offset.x / size.width.coerceAtLeast(1)) * 2f - 1f).coerceIn(-1f, 1f)
                        rigHolder.lookTargetY = ((offset.y / size.height.coerceAtLeast(1)) * 2f - 1f).coerceIn(-1f, 1f)
                    },
                    onDrag = { change, _ ->
                        val p = change.position
                        rigHolder.lookTargetX = ((p.x / size.width.coerceAtLeast(1)) * 2f - 1f).coerceIn(-1f, 1f)
                        rigHolder.lookTargetY = ((p.y / size.height.coerceAtLeast(1)) * 2f - 1f).coerceIn(-1f, 1f)
                    },
                    onDragEnd = { rigHolder.isTouching = false },
                    onDragCancel = { rigHolder.isTouching = false }
                )
            }
            .testTag("zara_animated_character_stage"),
        contentAlignment = Alignment.BottomCenter
    ) {
        if (rigAssets != null) {
            val showHearts = voiceActive && (activeMood == ZaraCharacterMood.LOVE_HEART || girlfriendMode) &&
                activeMood != ZaraCharacterMood.SLEEPING
            Canvas(modifier = Modifier.fillMaxSize()) {
                val tick = drawTick.longValue
                if (tick >= 0L) {
                    val pose = rigHolder.pose
                    renderer.drawCharacter(
                        scope = this,
                        assets = rigAssets,
                        pose = pose
                    )

                    if (showHearts) {
                        val floatLoop = (pose.timeSec * 0.34f) % 1f
                        val w = size.width
                        val h = size.height
                        for (i in 0..4) {
                            val t = (floatLoop + i * 0.2f) % 1f
                            val hx = w * (0.28f + (i % 3) * 0.22f) + sin(t * 6.28f + i) * 10.dp.toPx()
                            val hy = h * (0.58f - t * 0.45f)
                            val alpha = sin(t * Math.PI).toFloat().coerceIn(0f, 0.72f)
                            val hs = (7f + (i % 3) * 3f).dp.toPx()
                            val heartPath = Path().apply {
                                moveTo(hx, hy + hs * 0.3f)
                                cubicTo(hx - hs, hy - hs * 0.4f, hx - hs * 0.5f, hy - hs * 1.1f, hx, hy - hs * 0.45f)
                                cubicTo(hx + hs * 0.5f, hy - hs * 1.1f, hx + hs, hy - hs * 0.4f, hx, hy + hs * 0.3f)
                                close()
                            }
                            drawPath(heartPath, color = Color(0xFFFF4D8D).copy(alpha = alpha))
                        }
                    }
                }
            }
        }

        // Cozy "Z z" indicator when Zara is in Sleeping Standby waiting to be called
        if (!voiceActive || activeMood == ZaraCharacterMood.SLEEPING) {
            Text(
                text = "z",
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = palette.primaryAccent.copy(alpha = 0.80f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 56.dp, end = 64.dp)
            )
            Text(
                text = "Z",
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 21.sp,
                color = palette.primaryAccentDeep.copy(alpha = 0.90f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 34.dp, end = 44.dp)
            )
        }
    }
}
