package com.example.ui

import android.graphics.Paint
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

/**
 * Full real-time animation & expression pose driving Zara's Seamless Unified 2.5D Model.
 */
data class ZaraRigPose(
    val timeSec: Float = 0f,
    val breath: Float = 0f,
    val torsoTiltDeg: Float = 0f,
    val torsoShiftX: Float = 0f,
    val torsoYaw: Float = 0f,
    val headRollDeg: Float = 0f,
    val headYaw: Float = 0f,
    val headPitch: Float = 0f,
    val hairSway: Float = 0f,
    val eyeOpen: Float = 1f,
    val happyClosedEyes: Boolean = false,
    val sleepingEyes: Boolean = false,
    val gazeX: Float = 0f,
    val gazeY: Float = 0f,
    val mouthOpen: Float = 0f,
    val mouthRound: Float = 0.25f,
    val smileCurve: Float = 0.35f,
    val blushIntensity: Float = 0.20f,
    val activePoseKey: Int = POSE_IDLE,
    val prevPoseKey: Int = POSE_IDLE,
    val poseBlend: Float = 1f,
    val heartGlow: Float = 0f,
    val auraColor: Color = Color(0xFFFF8EC7)
) {
    companion object {
        const val POSE_IDLE = 0
        const val POSE_SLEEP = 1
        const val POSE_HEART = 2
        const val POSE_SHY = 3
        const val POSE_PLAYFUL = 4
    }
}

/**
 * Seamless Single-Mesh 2.5D Live2D Character Renderer:
 * - ZERO separated neck/shoulder/elbow cutouts — renders the user's exact character model
 *   as a single unbroken high-definition 10x14 2.5D skeletal mesh!
 * - Real-time continuous chest breathing, graceful waist/hip sway, gentle 3D head-turn parallax,
 *   flowing hair & sheer purple dupatta breeze waves, and subtle jaw drop!
 * - Smooth alpha crossfade between all 5 expressive poses (Idle, Sleep, Heart, Shy, Playful)
 *   plus pixel-locked real-time blinking eyelids, happy ^ ^ eyes, cheek blush, eye gleam,
 *   and 5-viseme live TTS lip-sync mouth!
 */
class ZaraLive2DRigRenderer {
    companion object {
        private const val MESH_COLS = 10
        private const val MESH_ROWS = 14
    }

    private val meshVerts = FloatArray((MESH_COLS + 1) * (MESH_ROWS + 1) * 2)
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    // Reusable scratch arrays & Paths -> zero per-frame garbage collection!
    private val ptScratch = FloatArray(2)
    private val pA = FloatArray(2)
    private val pB = FloatArray(2)
    private val pC = FloatArray(2)
    private val pD = FloatArray(2)
    private val pE = FloatArray(2)
    private val pF = FloatArray(2)

    private val reusablePath1 = Path()
    private val reusablePath2 = Path()
    private val reusablePath3 = Path()
    private val reusablePath4 = Path()

    private fun resolvePoseAsset(assets: ZaraLiveRigAssets, key: Int): ZaraUnifiedPoseAsset {
        return when (key) {
            ZaraRigPose.POSE_SLEEP -> assets.sleep
            ZaraRigPose.POSE_HEART -> assets.heart
            ZaraRigPose.POSE_SHY -> assets.shy
            ZaraRigPose.POSE_PLAYFUL -> assets.playful
            else -> assets.idle
        }
    }

    fun drawCharacter(
        scope: DrawScope,
        assets: ZaraLiveRigAssets,
        pose: ZaraRigPose
    ) {
        val stageW = scope.size.width
        val stageH = scope.size.height
        if (stageW <= 1f || stageH <= 1f) return

        val centerX = stageW * 0.5f + pose.torsoShiftX * stageW * 0.025f

        // 0) Soft High-Graphics Studio Rim-Glow Aura behind Zara
        val auraCenter = Offset(centerX, stageH * 0.44f)
        val auraR = stageH * (0.49f + pose.breath * 0.022f)
        scope.drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.55f),
                    pose.auraColor.copy(alpha = 0.24f),
                    Color.Transparent
                ),
                center = auraCenter,
                radius = auraR
            ),
            radius = auraR,
            center = auraCenter
        )

        val curAsset = resolvePoseAsset(assets, pose.activePoseKey)
        val blend = pose.poseBlend.coerceIn(0f, 1f)

        // Smooth crossfade when switching between poses (e.g., Sleep <-> Idle <-> Heart <-> Playful)
        if (blend < 0.99f && pose.prevPoseKey != pose.activePoseKey) {
            val prevAsset = resolvePoseAsset(assets, pose.prevPoseKey)
            drawSingleUnifiedPose(
                scope = scope,
                asset = prevAsset,
                pose = pose,
                alpha = (1f - blend).coerceIn(0f, 1f),
                drawFacialOverlays = (1f - blend) > 0.55f
            )
            drawSingleUnifiedPose(
                scope = scope,
                asset = curAsset,
                pose = pose,
                alpha = blend,
                drawFacialOverlays = blend >= 0.45f
            )
        } else {
            drawSingleUnifiedPose(
                scope = scope,
                asset = curAsset,
                pose = pose,
                alpha = 1f,
                drawFacialOverlays = true
            )
        }

        // Floating glowing crystal heart over her heart-hands pose
        if (pose.heartGlow > 0.06f) {
            val heartCenter = Offset(centerX, stageH * 0.47f)
            val hr = stageH * (0.042f + pose.heartGlow * 0.012f + sin(pose.timeSec * 5.2f) * 0.004f)
            scope.drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFF4D8D).copy(alpha = 0.34f * pose.heartGlow),
                        Color(0xFFFF8EC4).copy(alpha = 0.14f * pose.heartGlow),
                        Color.Transparent
                    ),
                    center = heartCenter,
                    radius = hr * 2.5f
                ),
                radius = hr * 2.5f,
                center = heartCenter
            )
            reusablePath1.reset()
            reusablePath1.moveTo(heartCenter.x, heartCenter.y + hr * 0.55f)
            reusablePath1.cubicTo(
                heartCenter.x - hr * 1.15f, heartCenter.y - hr * 0.15f,
                heartCenter.x - hr * 0.65f, heartCenter.y - hr * 1.05f,
                heartCenter.x, heartCenter.y - hr * 0.35f
            )
            reusablePath1.cubicTo(
                heartCenter.x + hr * 0.65f, heartCenter.y - hr * 1.05f,
                heartCenter.x + hr * 1.15f, heartCenter.y - hr * 0.15f,
                heartCenter.x, heartCenter.y + hr * 0.55f
            )
            reusablePath1.close()
            scope.drawPath(
                path = reusablePath1,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFFF7EB6).copy(alpha = 0.90f * pose.heartGlow),
                        Color(0xFFFF2E79).copy(alpha = 0.90f * pose.heartGlow)
                    ),
                    startY = heartCenter.y - hr,
                    endY = heartCenter.y + hr
                )
            )
        }
    }

    private fun drawSingleUnifiedPose(
        scope: DrawScope,
        asset: ZaraUnifiedPoseAsset,
        pose: ZaraRigPose,
        alpha: Float,
        drawFacialOverlays: Boolean
    ) {
        if (alpha <= 0.01f) return
        val stageW = scope.size.width
        val stageH = scope.size.height
        val anchor = asset.anchor
        val bmp = asset.bitmap
        val aspect = bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()

        val drawH = stageH * 0.96f * anchor.scaleAdjust
        val drawW = drawH * aspect
        val centerX = stageW * 0.5f + pose.torsoShiftX * stageW * 0.025f
        val left = centerX - drawW * 0.5f
        val top = stageH - drawH + stageH * (0.02f + anchor.verticalShiftFraction)

        val anchorHipX = centerX
        val anchorHipY = top + drawH * 0.95f
        val torsoTiltRad = pose.torsoTiltDeg * (PI.toFloat() / 180f)
        val headRollRad = pose.headRollDeg * (PI.toFloat() / 180f)
        val headPivotX = left + anchor.headCenterU * drawW
        val headPivotY = top + (anchor.headCenterV + 0.085f) * drawH

        fun mapModelPoint(u: Float, v: Float, out: FloatArray) {
            var nu = u
            var nv = v

            // 1) 2.5D Head Spherical Parallax & Subtle Head Tilt concentrated strictly in the head region
            val duH = u - anchor.headCenterU
            val dvH = v - anchor.headCenterV
            val headMask = exp(-((duH * duH) / 0.032f + (dvH * dvH) / 0.016f))
            val faceCenterMask = exp(-((duH * duH) / 0.012f + (dvH * dvH) / 0.008f))

            nu += pose.headYaw * 0.020f * faceCenterMask
            nv += pose.headPitch * 0.014f * faceCenterMask

            // 2) Smooth Jaw Drop synced live with speaking lip-sync
            if (anchor.supportsLiveFaceOverlay && pose.mouthOpen > 0.02f) {
                val jx = (u - anchor.mouthU) / 0.055f
                val jy = (v - (anchor.mouthV + 0.022f)) / 0.032f
                val jawW = if (v > anchor.mouthV - 0.005f) exp(-(jx * jx + jy * jy)) else 0f
                nv += pose.mouthOpen * 0.012f * jawW
            }

            // 3) Subtle Eye Pupil Gaze Pull
            if (anchor.supportsLiveFaceOverlay && pose.eyeOpen > 0.25f) {
                val dlx = (u - anchor.leftEyeU) / anchor.eyeHalfW
                val dly = (v - anchor.leftEyeV) / anchor.eyeHalfH
                val drx = (u - anchor.rightEyeU) / anchor.eyeHalfW
                val dry = (v - anchor.rightEyeV) / anchor.eyeHalfH
                val eyeW = (exp(-(dlx * dlx + dly * dly) * 1.3f) + exp(-(drx * drx + dry * dry) * 1.3f)) *
                    pose.eyeOpen.coerceIn(0f, 1f)
                nu += pose.gazeX * 0.0045f * eyeW
                nv += pose.gazeY * 0.0032f * eyeW
            }

            // 4) Flowing Hair & Sheer Purple Dupatta Wind Wave along outer edges
            val outerDist = abs(u - 0.50f)
            val clothWeight = smoothstep(0.18f, 0.40f, outerDist) * smoothstep(0.16f, 0.88f, v)
            val windWave = sin(pose.timeSec * 2.15f + v * 5.2f + u * 2.4f) * 0.011f * clothWeight
            val swayLag = -pose.hairSway * 0.016f * clothWeight
            nu += windWave + swayLag

            // 5) Natural Ribcage Breathing & Gentle Upper-Body Lift
            val chestWeight = exp(-((v - 0.44f) * (v - 0.44f)) / 0.036f)
            val breathScaleX = 1f + pose.breath * 0.018f * chestWeight
            val breathLiftY = -pose.breath * drawH * 0.011f * (1f - v).coerceIn(0f, 1f)

            var px = left + nu * drawW
            var py = top + nv * drawH

            // Gentle independent head roll around neck pivot (smooth Gaussian falloff so neck NEVER tears!)
            if (abs(headRollRad) > 0.001f && headMask > 0.02f) {
                val localRoll = headRollRad * headMask * 0.65f
                val cosR = cos(localRoll)
                val sinR = sin(localRoll)
                val rx = px - headPivotX
                val ry = py - headPivotY
                px = headPivotX + rx * cosR - ry * sinR
                py = headPivotY + rx * sinR + ry * cosR
            }

            // Full-body gentle sway & breathing from hip anchor
            val lx = (px - anchorHipX) * breathScaleX + pose.torsoYaw * drawW * 0.012f * (1f - v)
            val ly = (py - anchorHipY) + breathLiftY
            val bendFactor = (1f - v).coerceIn(0f, 1f)
            val localAngle = torsoTiltRad * bendFactor * 0.95f
            val cosA = cos(localAngle)
            val sinA = sin(localAngle)

            out[0] = anchorHipX + lx * cosA - ly * sinA
            out[1] = anchorHipY + lx * sinA + ly * cosA
        }

        // Populate 10x14 unified mesh
        var idx = 0
        for (row in 0..MESH_ROWS) {
            val v = row.toFloat() / MESH_ROWS.toFloat()
            for (col in 0..MESH_COLS) {
                val u = col.toFloat() / MESH_COLS.toFloat()
                mapModelPoint(u, v, ptScratch)
                meshVerts[idx] = ptScratch[0]
                meshVerts[idx + 1] = ptScratch[1]
                idx += 2
            }
        }

        bitmapPaint.alpha = (alpha * 255f).toInt().coerceIn(0, 255)
        scope.drawIntoCanvas { canvas ->
            canvas.nativeCanvas.drawBitmapMesh(
                bmp,
                MESH_COLS,
                MESH_ROWS,
                meshVerts,
                0,
                null,
                0,
                bitmapPaint
            )
        }

        if (!drawFacialOverlays || !anchor.supportsLiveFaceOverlay) return

        val headRefPx = drawW * anchor.headScaleFactor

        // Live Rosy Cheek Blush
        if (pose.blushIntensity > 0.08f) {
            drawLiveCheekBlush(scope, asset.palette, anchor, pose.blushIntensity * alpha, headRefPx, ::mapModelPoint)
        }

        // Live Blinking Eyelids / Happy ^ ^ Eyes / Sparkling Eye Gleam
        if (pose.eyeOpen < 0.96f || pose.happyClosedEyes || pose.sleepingEyes) {
            drawLiveEyelids(scope, asset.palette, anchor, pose, alpha, headRefPx, ::mapModelPoint)
        } else {
            drawEyeSparkleGleam(scope, anchor, pose, alpha, headRefPx, ::mapModelPoint)
        }

        // Live 5-Viseme Real-Time TTS Lip-Sync Mouth
        if (pose.mouthOpen > 0.04f) {
            drawLiveLipSyncMouth(scope, asset.palette, anchor, pose, alpha, headRefPx, ::mapModelPoint)
        }
    }

    private fun drawLiveCheekBlush(
        scope: DrawScope,
        palette: ZaraFacePalette,
        anchor: ZaraPoseFaceAnchor,
        intensity: Float,
        headRefPx: Float,
        mapModel: (Float, Float, FloatArray) -> Unit
    ) {
        val r = headRefPx * 0.105f
        for (i in 0..1) {
            val cxU = if (i == 0) anchor.leftEyeU - 0.008f else anchor.rightEyeU + 0.008f
            val cyV = if (i == 0) anchor.leftEyeV + 0.032f else anchor.rightEyeV + 0.032f
            mapModel(cxU, cyV, pA)
            val center = Offset(pA[0], pA[1])
            scope.drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.cheekBlush.copy(alpha = (intensity * 0.34f).coerceIn(0f, 0.38f)),
                        palette.cheekBlush.copy(alpha = (intensity * 0.12f).coerceIn(0f, 0.15f)),
                        Color.Transparent
                    ),
                    center = center,
                    radius = r
                ),
                radius = r,
                center = center
            )
        }
    }

    private fun drawEyeSparkleGleam(
        scope: DrawScope,
        anchor: ZaraPoseFaceAnchor,
        pose: ZaraRigPose,
        alpha: Float,
        headRefPx: Float,
        mapModel: (Float, Float, FloatArray) -> Unit
    ) {
        val shimmer = (0.35f + 0.45f * sin(pose.timeSec * 3.4f)).coerceIn(0.15f, 0.85f) * alpha
        val r = headRefPx * 0.011f
        for (i in 0..1) {
            val eu = (if (i == 0) anchor.leftEyeU else anchor.rightEyeU) - 0.006f + pose.gazeX * 0.003f
            val ev = (if (i == 0) anchor.leftEyeV else anchor.rightEyeV) - 0.004f + pose.gazeY * 0.002f
            mapModel(eu, ev, pA)
            scope.drawCircle(
                color = Color.White.copy(alpha = shimmer),
                radius = r,
                center = Offset(pA[0], pA[1])
            )
        }
    }

    private fun drawLiveEyelids(
        scope: DrawScope,
        palette: ZaraFacePalette,
        anchor: ZaraPoseFaceAnchor,
        pose: ZaraRigPose,
        alpha: Float,
        headRefPx: Float,
        mapModel: (Float, Float, FloatArray) -> Unit
    ) {
        val closeAmt = when {
            pose.sleepingEyes || pose.happyClosedEyes -> 1f
            else -> (1f - pose.eyeOpen).coerceIn(0f, 1f)
        }
        if (closeAmt <= 0.03f) return

        for (eyeIdx in 0..1) {
            val eu = if (eyeIdx == 0) anchor.leftEyeU else anchor.rightEyeU
            val ev = if (eyeIdx == 0) anchor.leftEyeV else anchor.rightEyeV
            val side = if (eyeIdx == 0) -1f else 1f
            val halfW = anchor.eyeHalfW * 1.12f
            val topV = ev - anchor.eyeHalfH * 1.15f
            val botV = ev + anchor.eyeHalfH * 1.05f
            val lidEdgeV = topV + (botV - topV) * closeAmt

            mapModel(eu + side * halfW, ev + 0.0015f, pA)
            mapModel(eu - side * halfW * 0.90f, ev + 0.003f, pB)
            mapModel(eu, topV - 0.002f, pC)
            mapModel(eu, botV + 0.002f, pD)
            mapModel(eu, lidEdgeV, pE)

            val lidCurveOffset = when {
                pose.happyClosedEyes -> -headRefPx * 0.025f
                pose.sleepingEyes -> headRefPx * 0.018f
                else -> headRefPx * (0.012f * closeAmt)
            }
            val ctrlX = pE[0]
            val ctrlY = pE[1] + lidCurveOffset

            reusablePath1.reset()
            reusablePath1.moveTo(pA[0], pA[1])
            reusablePath1.quadraticTo(pC[0], pC[1] - headRefPx * 0.010f, pB[0], pB[1])
            if (closeAmt > 0.85f) {
                reusablePath1.quadraticTo(pD[0], pD[1] + headRefPx * 0.006f, pA[0], pA[1])
            } else {
                reusablePath1.quadraticTo(ctrlX, ctrlY, pA[0], pA[1])
            }
            reusablePath1.close()

            scope.drawPath(
                path = reusablePath1,
                color = palette.eyelidSkin.copy(alpha = ((0.96f * closeAmt + 0.04f) * alpha).coerceIn(0f, 1f))
            )

            // Delicate eyelid crease
            reusablePath2.reset()
            reusablePath2.moveTo(pA[0], pA[1] - headRefPx * 0.015f)
            reusablePath2.quadraticTo(pC[0], pC[1] + headRefPx * 0.012f, pB[0], pB[1] - headRefPx * 0.010f)
            scope.drawPath(
                path = reusablePath2,
                color = palette.eyelidCrease.copy(alpha = 0.40f * closeAmt * alpha),
                style = Stroke(width = headRefPx * 0.0055f, cap = StrokeCap.Round)
            )

            // Crisp curved anime eyelash line
            val lashY = if (closeAmt > 0.85f) {
                (pA[1] + pB[1]) * 0.5f + lidCurveOffset
            } else {
                ctrlY
            }
            reusablePath3.reset()
            reusablePath3.moveTo(pA[0] + side * headRefPx * 0.006f, pA[1] + if (pose.happyClosedEyes) headRefPx * 0.004f else 0f)
            reusablePath3.quadraticTo(ctrlX, lashY, pB[0], pB[1])
            scope.drawPath(
                path = reusablePath3,
                color = palette.lashDark.copy(alpha = ((0.78f + 0.20f * closeAmt) * alpha).coerceIn(0f, 1f)),
                style = Stroke(
                    width = headRefPx * (if (pose.happyClosedEyes || pose.sleepingEyes) 0.014f else 0.011f),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
        }
    }

    private fun drawLiveLipSyncMouth(
        scope: DrawScope,
        palette: ZaraFacePalette,
        anchor: ZaraPoseFaceAnchor,
        pose: ZaraRigPose,
        alpha: Float,
        headRefPx: Float,
        mapModel: (Float, Float, FloatArray) -> Unit
    ) {
        val open = pose.mouthOpen.coerceIn(0f, 1f)
        if (open <= 0.04f) return

        val round = pose.mouthRound.coerceIn(0f, 1f)
        val halfW = anchor.mouthHalfW * (1f - round * 0.36f) + open * 0.003f
        val topHalfH = 0.003f + open * 0.0035f
        val botHalfH = 0.005f + open * 0.015f * (1f + round * 0.14f)
        val smileLift = pose.smileCurve * 0.003f * (1f - round * 0.5f)

        val mu = anchor.mouthU
        val mv = anchor.mouthV

        mapModel(mu - halfW, mv - smileLift, pA)
        mapModel(mu + halfW, mv - smileLift, pB)
        mapModel(mu, mv - topHalfH, pC)
        mapModel(mu, mv + botHalfH, pD)
        mapModel(mu, mv + botHalfH * 0.48f, pE)
        mapModel(mu, mv - topHalfH * 0.15f, pF)

        // Glossy lower lip cushion
        reusablePath1.reset()
        reusablePath1.moveTo(pA[0], pA[1])
        reusablePath1.quadraticTo(pD[0], pD[1] + headRefPx * 0.022f, pB[0], pB[1])
        reusablePath1.quadraticTo(pD[0], pD[1] - headRefPx * 0.002f, pA[0], pA[1])
        reusablePath1.close()
        scope.drawPath(
            path = reusablePath1,
            color = palette.lipLower.copy(alpha = ((0.86f * open + 0.14f) * alpha).coerceIn(0f, 0.94f))
        )

        // Inner mouth cavity
        reusablePath2.reset()
        reusablePath2.moveTo(pA[0], pA[1])
        reusablePath2.quadraticTo(pC[0], pC[1], pB[0], pB[1])
        reusablePath2.quadraticTo(pD[0], pD[1], pA[0], pA[1])
        reusablePath2.close()
        scope.drawPath(
            path = reusablePath2,
            color = palette.mouthInnerDark.copy(alpha = alpha)
        )

        // Warm tongue curve on open vowels
        if (open > 0.25f) {
            val txSpan = (pB[0] - pA[0]) * 0.33f
            reusablePath3.reset()
            reusablePath3.moveTo(pE[0] - txSpan, pD[1] - headRefPx * 0.003f)
            reusablePath3.quadraticTo(pE[0], pE[1] - headRefPx * 0.006f * open, pE[0] + txSpan, pD[1] - headRefPx * 0.003f)
            reusablePath3.quadraticTo(pD[0], pD[1] + headRefPx * 0.002f, pE[0] - txSpan, pD[1] - headRefPx * 0.003f)
            reusablePath3.close()
            scope.drawPath(
                path = reusablePath3,
                color = palette.mouthTongue.copy(alpha = (open * 0.85f * alpha).coerceIn(0f, 0.86f))
            )
        }

        // Delicate upper white teeth shimmer
        if (open > 0.22f && round < 0.72f) {
            val teethSpan = (pB[0] - pA[0]) * 0.34f
            reusablePath4.reset()
            reusablePath4.moveTo(pF[0] - teethSpan, pC[1] + headRefPx * 0.002f)
            reusablePath4.quadraticTo(pC[0], pC[1] + headRefPx * 0.001f, pF[0] + teethSpan, pC[1] + headRefPx * 0.002f)
            reusablePath4.quadraticTo(pF[0], pC[1] + headRefPx * (0.010f + open * 0.007f), pF[0] - teethSpan, pC[1] + headRefPx * 0.002f)
            reusablePath4.close()
            scope.drawPath(
                path = reusablePath4,
                color = Color(0xFFFFF8F9).copy(alpha = 0.88f * alpha)
            )
        }

        // Smooth coral upper lip contour
        reusablePath1.reset()
        reusablePath1.moveTo(pA[0], pA[1])
        reusablePath1.quadraticTo(pC[0], pC[1] - headRefPx * 0.002f, pB[0], pB[1])
        scope.drawPath(
            path = reusablePath1,
            color = palette.lipUpper.copy(alpha = 0.94f * alpha),
            style = Stroke(width = headRefPx * 0.010f, cap = StrokeCap.Round)
        )
    }

    private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }
}
