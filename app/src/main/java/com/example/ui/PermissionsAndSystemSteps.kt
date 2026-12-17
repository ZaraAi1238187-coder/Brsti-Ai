package com.example.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.HeadsetMic
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.ZaraAwakeningAudioEngine
import com.example.ui.theme.PlusJakartaSansFontFamily
import kotlinx.coroutines.delay

private data class RuntimePermItem(
    val id: String,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val permission: String?,
    val required: Boolean = false
)

private fun buildPermissionItems(): List<RuntimePermItem> = listOf(
    RuntimePermItem(
        id = "mic",
        title = "Microphone",
        description = "Taaki tum Brsti se baat kar sako. Zaroori hai.",
        icon = Icons.Outlined.Mic,
        permission = Manifest.permission.RECORD_AUDIO,
        required = true
    ),
    RuntimePermItem(
        id = "phone_call",
        title = "Phone Calls & Screener",
        description = "Call lagane, incoming call pehchanne aur Brsti ke call uthane ke liye.",
        icon = Icons.Outlined.Phone,
        permission = Manifest.permission.CALL_PHONE
    ),
    RuntimePermItem(
        id = "phone_state",
        title = "Call Status & Answer",
        description = "Kaun call kar raha hai yeh dekhne aur female voice mein call sambhalne ke liye.",
        icon = Icons.Outlined.Phone,
        permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Manifest.permission.ANSWER_PHONE_CALLS
        } else {
            Manifest.permission.READ_PHONE_STATE
        }
    ),
    RuntimePermItem(
        id = "contacts",
        title = "Contacts",
        description = "Naam bolkar call ya message bhejne ke liye.",
        icon = Icons.Outlined.Contacts,
        permission = Manifest.permission.READ_CONTACTS
    ),
    RuntimePermItem(
        id = "notif",
        title = "Notifications & Alerts",
        description = "Brsti ki apni notification, jo use reminders, messages aur alerts ke liye chalu rakhti hai.",
        icon = Icons.Outlined.NotificationsNone,
        permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.POST_NOTIFICATIONS
        } else {
            null
        }
    ),
    RuntimePermItem(
        id = "camera",
        title = "Camera (Live Video Call)",
        description = "Live video call karne aur jo tum phone se dikhao wo dekhne ke liye.",
        icon = Icons.Outlined.CameraAlt,
        permission = Manifest.permission.CAMERA
    ),
    RuntimePermItem(
        id = "location",
        title = "Location",
        description = "Mausam, raasta, aur tum kahan ho.",
        icon = Icons.Outlined.LocationOn,
        permission = Manifest.permission.ACCESS_COARSE_LOCATION
    ),
    RuntimePermItem(
        id = "bluetooth",
        title = "Bluetooth",
        description = "Taaki uski awaaz tumhare earbuds ya speaker par aaye.",
        icon = Icons.Outlined.Bluetooth,
        permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Manifest.permission.BLUETOOTH_CONNECT
        } else {
            null
        }
    )
)

private fun isPermissionGranted(context: Context, permission: String?): Boolean {
    if (permission == null) return true
    return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}

/**
 * Step 3 of Zara Ai onboarding (matches Video 2 frames 00:07–00:42):
 * Glassmorphic runtime permissions checklist over the ambient neural constellation sphere,
 * sequential "Sab allow karo" -> "Pooch raha hai..." button, and "Aage badho" unlocking
 * the moment Microphone permission is granted.
 */
@Composable
fun PermissionsSetupStep(
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onSpeakLine: (String) -> Unit,
    onContinueToSystemStep: () -> Unit
) {
    val context = LocalContext.current
    val items = remember { buildPermissionItems() }

    var refreshTick by remember { mutableIntStateOf(0) }
    var showSecondaryCaption by remember { mutableStateOf(false) }
    var askingQueue by remember { mutableStateOf<List<String>>(emptyList()) }
    var isAskingSequentially by remember { mutableStateOf(false) }

    val grantedMap = remember(refreshTick) {
        items.associate { item -> item.id to isPermissionGranted(context, item.permission) }
    }
    val micGranted = grantedMap["mic"] == true
    val allGranted = items.all { grantedMap[it.id] == true }

    val singlePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        refreshTick++
        if (isAskingSequentially) {
            val remaining = askingQueue.drop(1)
            askingQueue = remaining
            if (remaining.isEmpty()) {
                isAskingSequentially = false
            }
        }
    }

    // Walk sequentially through queued permissions one-by-one (matching frames 00:12–00:41)
    LaunchedEffect(isAskingSequentially, askingQueue) {
        if (isAskingSequentially && askingQueue.isNotEmpty()) {
            delay(220L)
            singlePermissionLauncher.launch(askingQueue.first())
        }
    }

    // The exact moment Microphone permission is granted, lock in 24×7 background assistant!
    LaunchedEffect(micGranted) {
        if (micGranted) {
            com.example.service.ZaraFloatingOverlayService.start(
                context = context,
                wakeWordEnabled = true
            )
        }
    }

    LaunchedEffect(Unit) {
        onSpeakLine(
            "এবার আমাকে তোমার কথা শুনতে হবে, আর তোমার ফোনটা সুন্দর করে সামলাতে হবে। তাই এই পারমিশনগুলো দিয়ে দাও, এগুলো শুধু তোমার সাহায্যের জন্যই চাইছি।"
        )
        delay(3200L)
        showSecondaryCaption = true
    }

    Box(modifier = Modifier.fillMaxSize()) {
        CosmicNeuralWebBackdrop(centerYFraction = 0.40f, webAlpha = 0.60f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CosmicOnboardingTopBar(
                showSkip = false,
                isMuted = isMuted,
                onSkip = {},
                onToggleMute = onToggleMute
            )

            // Scrollable Top Narrative + Permission Cards
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WordByWordRevealText(
                    text = "Ab mujhe tumhari awaaz\nsunni hai, aur tumhara\nphone sambhalna hai. Bas\nye permissions de do.",
                    highlightedPhrases = listOf("awaaz\nsunni", "awaaz", "sunni", "phone sambhalna"),
                    highlightColor = CosmicAccentBlue,
                    wordDelayMs = 135L,
                    textAlign = TextAlign.Start,
                    textStyle = TextStyle(
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        lineHeight = 32.sp,
                        color = CosmicTextWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                androidx.compose.animation.AnimatedVisibility(
                    visible = showSecondaryCaption,
                    enter = fadeIn()
                ) {
                    Text(
                        text = "Aur haan, ye sab main sirf tumhari madad ke liye maang rahi hoon: tumhare call, message, alarm aur gaane sambhalne ke liye.",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        color = Color(0xFFBBD3F0)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Ek tap — Android ek-ek karke sab poochega. Sirf microphone zaroori hai; baaki se wo kaam ki banti hai.",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    color = CosmicTextMuted.copy(alpha = 0.9f)
                )

                items.forEach { item ->
                    val granted = grantedMap[item.id] == true
                    OnboardingSetupCard(
                        icon = item.icon,
                        title = item.title,
                        description = item.description,
                        isCompleted = granted,
                        onClick = {
                            if (!granted && item.permission != null && !isAskingSequentially) {
                                singlePermissionLauncher.launch(item.permission)
                            }
                        },
                        modifier = Modifier.testTag("perm_card_${item.id}")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
            }

            // Fixed Bottom Dock matching frames 00:07–00:42
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!allGranted) {
                    Button(
                        onClick = {
                            val pending = items
                                .filter { grantedMap[it.id] != true && it.permission != null }
                                .mapNotNull { it.permission }
                            if (pending.isNotEmpty() && !isAskingSequentially) {
                                askingQueue = pending
                                isAskingSequentially = true
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("permissions_allow_all_button"),
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            contentColor = CosmicTextWhite
                        ),
                        border = BorderStroke(
                            1.2.dp,
                            if (isAskingSequentially) CosmicButtonBorder.copy(alpha = 0.45f) else CosmicAccentBlue
                        ),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    brush = Brush.horizontalGradient(
                                        if (isAskingSequentially) {
                                            listOf(Color(0xFF0E1C31), Color(0xFF0E1C31))
                                        } else {
                                            listOf(Color(0xFF0F2D59), Color(0xFF164380))
                                        }
                                    ),
                                    shape = RoundedCornerShape(28.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = if (isAskingSequentially) CosmicTextMuted else CosmicTextWhite,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isAskingSequentially) "Pooch rahi hoon..." else "Sab allow karo",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.sp,
                                    color = if (isAskingSequentially) CosmicTextMuted else CosmicTextWhite
                                )
                            }
                        }
                    }
                }

                // Button 2: "Aage badho" (unlocks as soon as Microphone is granted!)
                Button(
                    onClick = {
                        if (micGranted) {
                            onSpeakLine("ধন্যবাদ! এখন থেকে আমি তোমার সব কথা শুনতে পারব।")
                            onContinueToSystemStep()
                        } else {
                            val micPerm = items.firstOrNull { it.id == "mic" }?.permission
                            if (micPerm != null && !isAskingSequentially) {
                                singlePermissionLauncher.launch(micPerm)
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("permissions_continue_button"),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = if (micGranted) CosmicTextWhite else CosmicTextMuted
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (micGranted) CosmicAccentBlue.copy(alpha = 0.85f) else CosmicButtonBorder.copy(alpha = 0.35f)
                    ),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                brush = Brush.horizontalGradient(
                                    if (micGranted) {
                                        listOf(Color(0xFF143D73), Color(0xFF1C5AA8))
                                    } else {
                                        listOf(
                                            Color(0xFF101D30).copy(alpha = 0.72f),
                                            Color(0xFF101D30).copy(alpha = 0.72f)
                                        )
                                    }
                                ),
                                shape = RoundedCornerShape(28.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = if (micGranted) CosmicTextWhite else CosmicTextMuted.copy(alpha = 0.6f),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Aage badho",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.5.sp,
                                color = if (micGranted) CosmicTextWhite else CosmicTextMuted.copy(alpha = 0.6f)
                            )
                        }
                    }
                }

                if (!micGranted) {
                    Text(
                        text = "Microphone allow hote hi 'Aage badho' khul jayega.",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 11.5.sp,
                        color = CosmicTextMuted.copy(alpha = 0.82f),
                        textAlign = TextAlign.Center
                    )
                }

                CosmicStepDotsIndicator(
                    activeIndex = 2,
                    totalSteps = 5,
                    modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
                )
            }
        }
    }
}

/**
 * Step 4 of Zara Ai onboarding (matches Video 2 frames 00:43–01:10):
 * System settings switches (Battery optimisation, Notification access, Default assistant,
 * expandable "Switch grey dikh raha hai?" guide) + glowing "Ho gaya" CTA.
 */
@Composable
fun SystemSetupStep(
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onSpeakLine: (String) -> Unit,
    onCompleteSystemSetup: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var batteryIgnored by remember { mutableStateOf(checkBatteryOptimizationsIgnored(context)) }
    var overlayGranted by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var visitedAssistantSettings by remember { mutableStateOf(false) }
    var visitedBatterySettings by remember { mutableStateOf(false) }
    var showGreySwitchHelp by remember { mutableStateOf(false) }

    // Re-check system statuses every time user returns from Android Settings!
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                batteryIgnored = checkBatteryOptimizationsIgnored(context)
                overlayGranted = Settings.canDrawOverlays(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        delay(250L)
        onSpeakLine("আর মাত্র শেষ ধাপ। এই সুইচগুলো অন করে দিলে আমি তোমার ফোনের সব কাজ নিজেই করে দিতে পারব।")
    }

    val batteryDone = batteryIgnored || visitedBatterySettings

    Box(modifier = Modifier.fillMaxSize()) {
        CosmicNeuralWebBackdrop(centerYFraction = 0.36f, webAlpha = 0.58f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CosmicOnboardingTopBar(
                showSkip = false,
                isMuted = isMuted,
                onSkip = {},
                onToggleMute = onToggleMute
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WordByWordRevealText(
                    text = "Aakhri kadam. Ye switch on\nkaroge, to main tumhare\nphone pe khud kaam kar\npaungi.",
                    highlightedPhrases = listOf("khud kaam"),
                    highlightColor = CosmicAccentBlue,
                    wordDelayMs = 150L,
                    textAlign = TextAlign.Start,
                    textStyle = TextStyle(
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        lineHeight = 32.sp,
                        color = CosmicTextWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Battery zaroori hai — isi se screen off hone par wo chup nahi hoti. Baaki optional hain par unse wo kahin zyada kaam ki ho jaati hai.",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    color = CosmicTextMuted.copy(alpha = 0.9f)
                )

                // Card 1: Battery — optimisation band
                OnboardingSetupCard(
                    icon = Icons.Outlined.BatteryChargingFull,
                    title = "Battery —\noptimisation band",
                    description = "Zaroori hai. Iske bina phone background me Brsti ko band kar deta hai aur wo chup ho jaati hai. Tap karo, phir Allow chuno.",
                    isCompleted = batteryDone,
                    onClick = {
                        visitedBatterySettings = true
                        openSystemSettingsSafe(
                            context,
                            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                        )
                    },
                    modifier = Modifier.testTag("system_battery_card")
                )

                // Card 2: Phone Launcher Floating Overlay Access
                OnboardingSetupCard(
                    icon = Icons.Outlined.Layers,
                    title = "Phone Launcher Overlay",
                    description = "Phone ke real home screen par Brsti Galaxy Orbit aur 24×7 assistant dikhane ke liye Allow karo.",
                    isCompleted = overlayGranted,
                    onClick = {
                        val intent = Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}")
                        )
                        openSystemSettingsSafe(context, intent)
                    },
                    modifier = Modifier.testTag("system_overlay_card")
                )

                // Card 3: Expandable "Switch grey dikh raha hai?" guide card (matches frame 01:08–01:09)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFF0C182B).copy(alpha = 0.78f))
                        .border(1.dp, CosmicButtonBorder.copy(alpha = 0.42f), RoundedCornerShape(18.dp))
                        .clickable { showGreySwitchHelp = !showGreySwitchHelp }
                        .padding(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF152842)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Info,
                                        contentDescription = null,
                                        tint = CosmicIceBlue,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Text(
                                    text = "Switch grey\ndikh raha hai?",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    lineHeight = 20.sp,
                                    color = CosmicTextWhite
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 6.dp)
                            ) {
                                Text(
                                    text = "Kaise theek karein",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 12.sp,
                                    color = CosmicIceBlue
                                )
                                Icon(
                                    imageVector = if (showGreySwitchHelp) {
                                        Icons.Rounded.KeyboardArrowUp
                                    } else {
                                        Icons.Rounded.KeyboardArrowDown
                                    },
                                    contentDescription = null,
                                    tint = CosmicIceBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = showGreySwitchHelp,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "App info → ⋮ (upar right) → Allow restricted settings, phir dobara try karo.",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 12.5.sp,
                                    lineHeight = 18.sp,
                                    color = CosmicTextMuted
                                )
                                Text(
                                    text = "App info kholein →",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = CosmicAccentBlue,
                                    modifier = Modifier
                                        .clickable {
                                            val appInfo = Intent(
                                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                Uri.fromParts("package", context.packageName, null)
                                            )
                                            openSystemSettingsSafe(context, appInfo)
                                        }
                                        .padding(vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                // Card 4: Default assistant
                OnboardingSetupCard(
                    icon = Icons.Outlined.HeadsetMic,
                    title = "Default assistant",
                    description = "Power button long-press karo ya kone se swipe karo aur use bulao. List me \"Brsti Ai\" chuno.",
                    isCompleted = visitedAssistantSettings,
                    onClick = {
                        visitedAssistantSettings = true
                        openSystemSettingsSafe(context, Intent(Settings.ACTION_VOICE_INPUT_SETTINGS))
                    },
                    modifier = Modifier.testTag("system_assistant_card")
                )

                Text(
                    text = "\"Baaki hai\" wali row par tap karo, uski system screen khulegi — kaam hone par yahan wapas aao. Inhe kal bhi badal sakte ho Settings → Permissions me.",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 11.5.sp,
                    lineHeight = 17.sp,
                    color = CosmicTextMuted.copy(alpha = 0.78f)
                )

                Spacer(modifier = Modifier.height(6.dp))
            }

            // Bottom "Ho gaya" button + 5-dot stepper (Dot 4 active in warm gold!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onCompleteSystemSetup,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("system_setup_done_button"),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = CosmicTextWhite
                    ),
                    border = BorderStroke(1.2.dp, CosmicAccentBlue.copy(alpha = 0.85f)),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                brush = Brush.horizontalGradient(
                                    listOf(Color(0xFF143C75), Color(0xFF1E5EB2))
                                ),
                                shape = RoundedCornerShape(28.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = CosmicTextWhite,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Ho gaya",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp,
                                color = CosmicTextWhite
                            )
                        }
                    }
                }

                CosmicStepDotsIndicator(
                    activeIndex = 3,
                    totalSteps = 5,
                    modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
                )
            }
        }
    }
}

/**
 * Step 5 Finale (matches Video 2 frames 01:11–01:17):
 * "Bas! Sab ho gaya." -> "Welcome to the future, boss. Main taiyaar hoon, bas bolo."
 * with glowing blue orb + spinning cosmic neural constellation, then enters Zara Ai!
 */
@Composable
fun FinalReadyStep(
    sfxEngine: ZaraAwakeningAudioEngine,
    onSpeakLine: (String) -> Unit,
    onFinishedAllOnboarding: () -> Unit
) {
    var phase by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        sfxEngine.playIdentityChord()
        onSpeakLine("ব্যস! সব সেটআপ হয়ে গেছে।")
        delay(2300L)
        phase = 1
        sfxEngine.playConstellationBloom()
        onSpeakLine("ফিউচারে স্বাগতম, বস! আমি তৈরি আছি, তুমি শুধু বলো।")
        delay(4200L)
        onFinishedAllOnboarding()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (phase == 1) onFinishedAllOnboarding()
            }
            .testTag("final_ready_screen")
    ) {
        CosmicNeuralWebBackdrop(
            centerYFraction = 0.42f,
            webAlpha = 0.80f,
            showCoreOrb = true
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(64.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 120.dp),
                contentAlignment = Alignment.Center
            ) {
                if (phase == 0) {
                    WordByWordRevealText(
                        text = "Bas! Sab ho gaya.",
                        highlightedPhrases = listOf("Sab ho gaya."),
                        highlightColor = CosmicAccentBlue,
                        wordDelayMs = 260L,
                        textAlign = TextAlign.Center,
                        textStyle = TextStyle(
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 30.sp,
                            lineHeight = 38.sp,
                            color = CosmicTextWhite
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    WordByWordRevealText(
                        text = "Welcome to the future,\nboss. Main taiyaar hoon,\nbas bolo.",
                        highlightedPhrases = listOf("Welcome to the future,"),
                        highlightColor = CosmicAccentBlue,
                        wordDelayMs = 220L,
                        textAlign = TextAlign.Start,
                        textStyle = TextStyle(
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 27.sp,
                            lineHeight = 36.sp,
                            color = CosmicTextWhite
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            CosmicStepDotsIndicator(
                activeIndex = 4,
                totalSteps = 5,
                modifier = Modifier.padding(bottom = 26.dp)
            )
        }
    }
}

@Composable
private fun OnboardingSetupCard(
    icon: ImageVector,
    title: String,
    description: String,
    isCompleted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (isCompleted) {
        CosmicButtonBorder.copy(alpha = 0.42f)
    } else {
        CosmicButtonBorder.copy(alpha = 0.55f)
    }
    val iconTint = if (isCompleted) CosmicAmberGold else CosmicIceBlue
    val iconBg = if (isCompleted) {
        CosmicAmberGold.copy(alpha = 0.16f)
    } else {
        Color(0xFF152946).copy(alpha = 0.9f)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF0C182B).copy(alpha = 0.78f))
            .border(1.dp, borderColor, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.5.sp,
                lineHeight = 20.sp,
                color = CosmicTextWhite
            )
            Text(
                text = description,
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 12.5.sp,
                lineHeight = 17.sp,
                color = Color(0xFFAEC4DF)
            )
        }

        if (isCompleted) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Allow ho gaya",
                tint = CosmicAmberGold,
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .size(20.dp)
            )
        } else {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(CosmicAmberGold.copy(alpha = 0.12f))
                    .border(1.dp, CosmicAmberGold.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Baaki hai",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = CosmicAmberGold
                )
            }
        }
    }
}

private fun checkBatteryOptimizationsIgnored(context: Context): Boolean {
    return try {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        pm?.isIgnoringBatteryOptimizations(context.packageName) == true
    } catch (_: Exception) {
        false
    }
}

private fun openSystemSettingsSafe(context: Context, intent: Intent) {
    try {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    } catch (_: Exception) {
        try {
            val fallback = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null)
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
        } catch (_: Exception) {
        }
    }
}
