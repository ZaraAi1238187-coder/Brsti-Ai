package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.projection.MediaProjectionManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.ScreenShare
import androidx.compose.material.icons.rounded.StopScreenShare
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.service.ZaraScreenShareService
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.PlusJakartaSansFontFamily
import kotlinx.coroutines.delay

/**
 * Full-screen Live Video Call with Zara Ai:
 * - Animated talking Zara companion with real-time lip-sync & expressions
 * - Real CameraX live front/back PiP camera preview + camera toggle
 * - Real Android MediaProjection Screen Share + live screen thumbnail
 * - Live Visual Vision ("Show Zara") so Zara sees your camera OR shared screen and speaks live
 * - Continuous hands-free cute female voice conversation throughout the call
 */
@Composable
fun ZaraLiveVideoCallScreen(
    palette: ZaraHomePalette,
    languageCode: String,
    uiLanguageCode: String,
    girlfriendMode: Boolean,
    isListening: Boolean,
    isSpeaking: Boolean,
    isGenerating: Boolean,
    liveSubtitleText: String,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onSpeakReaction: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onAnalyzeLiveFrame: (Bitmap, Boolean) -> Unit,
    onEndCall: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isMicMuted by remember { mutableStateOf(false) }
    var isCameraEnabled by remember { mutableStateOf(true) }
    var useFrontCamera by remember { mutableStateOf(true) }
    var callSeconds by remember { mutableIntStateOf(0) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }

    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val isScreenSharing by ZaraScreenShareService.isSharing.collectAsStateWithLifecycle()
    val sharedScreenBitmap by ZaraScreenShareService.latestScreenBitmap.collectAsStateWithLifecycle()

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPerm = granted
        if (!granted) {
            isCameraEnabled = false
        }
    }

    val screenShareLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            ZaraScreenShareService.start(context, result.resultCode, data)
            val msg = when (languageCode.lowercase()) {
                "bn" -> "দারুণ! আমি এখন তোমার স্ক্রিন দেখতে পাচ্ছি। কিছু জানতে চাইলে বলো!"
                "en" -> "Awesome! I can see your screen now. Just ask me anything!"
                else -> "बढ़िया! अब मैं तुम्हारी स्क्रीन देख सकती हूँ। जो पूछना है बोलो!"
            }
            onSpeakReaction(msg)
        } else {
            Toast.makeText(context, "Screen share cancelled", Toast.LENGTH_SHORT).show()
        }
    }

    fun finishVideoCall() {
        if (isScreenSharing) {
            ZaraScreenShareService.stop(context)
        }
        onStopListening()
        onStopSpeaking()
        onEndCall()
    }

    BackHandler { finishVideoCall() }

    // Request Camera permission cleanly when video call opens
    LaunchedEffect(Unit) {
        if (!hasCameraPerm) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
        val greeting = when (languageCode.lowercase()) {
            "bn" -> if (girlfriendMode) "হাই জানু! ভিডিও কলে তোমাকে দেখে মনটা ভরে গেল। বলো কী করছো?" else "হাই! ভিডিও কল চালু হয়ে গেছে। তুমি ক্যামেরা বা স্ক্রিন শেয়ার করে আমাকে যা খুশি দেখাতে পারো!"
            "en" -> if (girlfriendMode) "Hi love! So happy to see you on video call. Tell me what you're up to!" else "Hi! Live video call is on. Show me your camera or share your screen anytime!"
            else -> if (girlfriendMode) "हाय जान! वीडियो कॉल पर तुम्हें देखकर दिल खुश हो गया। बताओ क्या कर रहे हो?" else "हाय! लाइव वीडियो कॉल शुरू हो गई है। तुम कैमरा या स्क्रीन शेयर करके मुझे कुछ भी दिखा सकते हो!"
        }
        onSpeakReaction(greeting)
    }

    // Live call duration timer
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            callSeconds++
        }
    }

    // Hands-free continuous conversation loop during the video call
    LaunchedEffect(isMicMuted, isListening, isSpeaking, isGenerating) {
        if (!isMicMuted && !isListening && !isSpeaking && !isGenerating) {
            delay(750L)
            if (!isMicMuted && !isListening && !isSpeaking && !isGenerating) {
                onStartListening()
            }
        }
    }

    // Bind / rebind CameraX PreviewView smoothly whenever camera toggle or lens changes
    DisposableEffect(previewViewRef, hasCameraPerm, isCameraEnabled, useFrontCamera) {
        val pv = previewViewRef
        var providerRef: ProcessCameraProvider? = null
        if (pv != null && hasCameraPerm && isCameraEnabled) {
            val future = ProcessCameraProvider.getInstance(context)
            future.addListener({
                try {
                    val provider = future.get()
                    providerRef = provider
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = pv.surfaceProvider
                    }
                    val selector = if (useFrontCamera) {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    } else {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    }
                    provider.unbindAll()
                    provider.bindToLifecycle(lifecycleOwner, selector, preview)
                } catch (_: Exception) {
                }
            }, ContextCompat.getMainExecutor(context))
        }
        onDispose {
            try {
                providerRef?.unbindAll()
            } catch (_: Exception) {
            }
        }
    }

    val mins = callSeconds / 60
    val secs = callSeconds % 60
    val formattedTimer = remember(callSeconds) { "%02d:%02d".format(mins, secs) }

    val showZaraLabel = when (uiLanguageCode.lowercase()) {
        "bn" -> if (isScreenSharing) "স্ক্রিন দেখাও" else "ক্যামেরা দেখাও"
        "en" -> if (isScreenSharing) "Show Screen to Brsti" else "Show Camera to Brsti"
        else -> if (isScreenSharing) "बृष्टि को स्क्रीन दिखाओ" else "बृष्टि को कैमरा दिखाओ"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF070812), Color(0xFF0F1226), Color(0xFF06070E))
                )
            )
    ) {
        // 1. Full-Screen Animated Zara Companion Stage
        ZaraAnimatedCharacterStage(
            palette = palette,
            customCharacterPath = null,
            voiceActive = !isMicMuted,
            isSpeaking = isSpeaking,
            isListening = isListening,
            isGenerating = isGenerating,
            girlfriendMode = girlfriendMode,
            autonomousEnabled = true,
            languageCode = languageCode,
            onToggleVoiceActive = { active -> isMicMuted = !active },
            onSpeakReaction = onSpeakReaction,
            onStopSpeaking = onStopSpeaking,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle dark gradient scrim at top & bottom for razor-sharp HUD contrast
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))
                    )
                )
        )

        // 2. Top Call Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0xFF14182B).copy(alpha = 0.82f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
            ) {
                IconButton(
                    onClick = { finishVideoCall() },
                    modifier = Modifier.testTag("video_call_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF14182B).copy(alpha = 0.85f),
                border = BorderStroke(
                    1.dp,
                    if (isScreenSharing) NeonCyan else EmeraldPulse.copy(alpha = 0.7f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(if (isScreenSharing) NeonCyan else EmeraldPulse)
                    )
                    Text(
                        text = if (isScreenSharing) "SCREEN LIVE • $formattedTimer" else "BRSTI LIVE • $formattedTimer",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.size(48.dp))
        }

        // 3. Top-Right Floating Self-Camera PiP + Live Screen Share Preview
        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 72.dp, end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.End
        ) {
            // Self Camera PiP Card
            Surface(
                modifier = Modifier
                    .size(width = 114.dp, height = 156.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable {
                        if (hasCameraPerm && isCameraEnabled) {
                            useFrontCamera = !useFrontCamera
                        } else if (!hasCameraPerm) {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        } else {
                            isCameraEnabled = true
                        }
                    }
                    .testTag("video_call_camera_pip"),
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF121629),
                border = BorderStroke(1.5.dp, palette.primaryAccent.copy(alpha = 0.85f))
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (hasCameraPerm && isCameraEnabled) {
                        AndroidView(
                            factory = { ctx ->
                                PreviewView(ctx).apply {
                                    scaleType = PreviewView.ScaleType.FILL_CENTER
                                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                                    previewViewRef = this
                                }
                            },
                            update = { pv -> previewViewRef = pv },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VideocamOff,
                                contentDescription = "Camera Off",
                                tint = Color.White.copy(alpha = 0.65f),
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (hasCameraPerm) "Camera Off" else "Tap Allow",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.75f)
                            )
                        }
                    }

                    // Small corner label
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.48f))
                            .padding(vertical = 3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (useFrontCamera) "You • Front" else "Rear Cam",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }

            // Live Screen Share Preview Thumbnail (only visible while sharing!)
            AnimatedVisibility(
                visible = isScreenSharing,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    modifier = Modifier.size(width = 114.dp, height = 96.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF0C1A2B),
                    border = BorderStroke(1.5.dp, NeonCyan)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        val bmp = sharedScreenBitmap
                        if (bmp != null && !bmp.isRecycled) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Shared screen preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Screen Live",
                                    fontSize = 11.sp,
                                    color = NeonCyan,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(Color.Black.copy(alpha = 0.58f))
                                .padding(vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Screen Shared",
                                fontSize = 9.5.sp,
                                color = NeonCyan,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // 4. Bottom Subtitle + "Show Zara" Vision Trigger + 5-Button Video Call Dock
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Live Subtitle Bubble
            if (liveSubtitleText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF101528).copy(alpha = 0.84f),
                    border = BorderStroke(1.dp, palette.secondaryGlow.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = liveSubtitleText,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        color = Color.White,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            // "Show Camera / Screen to Zara" Instant AI Vision Button
            Surface(
                onClick = {
                    val frame: Bitmap? = if (isScreenSharing && sharedScreenBitmap != null && !sharedScreenBitmap!!.isRecycled) {
                        sharedScreenBitmap
                    } else {
                        previewViewRef?.bitmap
                    }
                    if (frame != null) {
                        onAnalyzeLiveFrame(frame, isScreenSharing)
                    } else {
                        Toast.makeText(
                            context,
                            if (isScreenSharing) "Waiting for screen frame..." else "Turn on camera first",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                shape = RoundedCornerShape(26.dp),
                color = if (isScreenSharing) NeonCyan.copy(alpha = 0.22f) else palette.primaryAccent.copy(alpha = 0.26f),
                border = BorderStroke(
                    1.2.dp,
                    if (isScreenSharing) NeonCyan else palette.primaryAccent
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("video_call_show_zara_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Visibility,
                        contentDescription = null,
                        tint = if (isScreenSharing) NeonCyan else Color(0xFFFFB2D8),
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (isGenerating) "Brsti dekh rahi hai..." else showZaraLabel,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Color.White
                    )
                }
            }

            // 5-Button Video Call Controls Bar
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = Color(0xFF121629).copy(alpha = 0.90f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 1. Mic Mute
                    VideoCallDockButton(
                        icon = if (isMicMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                        contentDescription = if (isMicMuted) "Unmute mic" else "Mute mic",
                        containerColor = if (isMicMuted) CrimsonAlert.copy(alpha = 0.28f) else Color(0xFF1E2642),
                        iconTint = if (isMicMuted) CrimsonAlert else Color.White,
                        testTag = "video_call_mute_button",
                        onClick = {
                            isMicMuted = !isMicMuted
                            if (isMicMuted) onStopListening() else onStartListening()
                        }
                    )

                    // 2. Camera On/Off
                    VideoCallDockButton(
                        icon = if (isCameraEnabled && hasCameraPerm) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                        contentDescription = "Toggle camera",
                        containerColor = if (isCameraEnabled && hasCameraPerm) Color(0xFF1E2642) else CrimsonAlert.copy(alpha = 0.28f),
                        iconTint = if (isCameraEnabled && hasCameraPerm) Color.White else CrimsonAlert,
                        testTag = "video_call_camera_toggle_button",
                        onClick = {
                            if (!hasCameraPerm) {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            } else {
                                isCameraEnabled = !isCameraEnabled
                            }
                        }
                    )

                    // 3. Flip Camera
                    VideoCallDockButton(
                        icon = Icons.Rounded.Cameraswitch,
                        contentDescription = "Switch front or rear camera",
                        containerColor = Color(0xFF1E2642),
                        iconTint = Color.White,
                        testTag = "video_call_flip_camera_button",
                        onClick = {
                            if (hasCameraPerm && isCameraEnabled) {
                                useFrontCamera = !useFrontCamera
                            }
                        }
                    )

                    // 4. Screen Share Toggle
                    VideoCallDockButton(
                        icon = if (isScreenSharing) Icons.Rounded.StopScreenShare else Icons.Rounded.ScreenShare,
                        contentDescription = if (isScreenSharing) "Stop screen share" else "Share screen",
                        containerColor = if (isScreenSharing) NeonCyan else Color(0xFF1E2642),
                        iconTint = if (isScreenSharing) ObsidianDeep else NeonCyan,
                        testTag = "video_call_screen_share_button",
                        onClick = {
                            if (isScreenSharing) {
                                ZaraScreenShareService.stop(context)
                            } else {
                                val mgr = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
                                if (mgr != null) {
                                    screenShareLauncher.launch(mgr.createScreenCaptureIntent())
                                }
                            }
                        }
                    )

                    // 5. End Call
                    VideoCallDockButton(
                        icon = Icons.Rounded.CallEnd,
                        contentDescription = "End live video call",
                        containerColor = CrimsonAlert,
                        iconTint = Color.White,
                        testTag = "video_call_end_button",
                        onClick = { finishVideoCall() }
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoCallDockButton(
    icon: ImageVector,
    contentDescription: String,
    containerColor: Color,
    iconTint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        modifier = Modifier
            .size(52.dp)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
