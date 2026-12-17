package com.example.ui

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FaceRetouchingNatural
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SettingsAccessibility
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.AppConfig
import com.example.data.DeviceTelemetryHelper
import com.example.data.ElevenLabsFemaleVoice
import com.example.data.MAX_VOICE_GUARDIAN_PROFILES
import com.example.data.UserProfile
import com.example.data.VoiceEnrollResult
import com.example.data.VoiceGuardianEngine
import com.example.data.VoiceVerifyResult
import com.example.data.ZARA_VOICE_PRESETS
import com.example.data.ZaraOfflineBrain
import com.example.data.extractCleanGeminiApiKey
import com.example.service.ZaraCallScreeningService
import com.example.service.ZaraNotificationListenerService
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.AccessStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Smooth Scroll-Reveal & Staggered Entrance wrapper for Settings cards:
 * Every card glides upward with a gentle spring scale + fade-in as you open and scroll down Settings!
 */
@Composable
private fun StaggeredSettingsItem(
    index: Int,
    content: @Composable () -> Unit
) {
    val alpha = remember { Animatable(0f) }
    val offsetY = remember { Animatable(38f) }
    val scale = remember { Animatable(0.95f) }

    LaunchedEffect(Unit) {
        val staggerMs = (index.coerceAtMost(5) * 48L)
        if (staggerMs > 0L) delay(staggerMs)
        launch {
            alpha.animateTo(1f, animationSpec = tween(280, easing = FastOutSlowInEasing))
        }
        launch {
            offsetY.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            scale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    Box(
        modifier = Modifier.graphicsLayer {
            this.alpha = alpha.value
            this.translationY = offsetY.value
            this.scaleX = scale.value
            this.scaleY = scale.value
        }
    ) {
        content()
    }
}

@Composable
fun SettingsScreen(
    customCharacterPath: String?,
    currentThemeKey: String,
    currentEdgeLightingKey: String,
    edgeLightingAlwaysOn: Boolean,
    floatingOverlayEnabled: Boolean,
    currentVoicePresetKey: String,
    girlfriendMode: Boolean,
    autonomousCharacter: Boolean,
    voiceFeatureActive: Boolean,
    alwaysActive24x7: Boolean,
    notificationReaderEnabled: Boolean,
    callScreeningEnabled: Boolean,
    callScreeningBlockUnknown: Boolean,
    callScreeningVipNumbers: String,
    appLanguage: String,
    uiLanguage: String = "bn",
    autoUserId: String = "",
    voiceGuardianEnabled: Boolean,
    voiceGuardianProfile: String,
    voiceGuardianSensitivity: String,
    deviceId: String,
    isSignedIn: Boolean,
    isElevenLabsActive: Boolean,
    elevenLabsFemaleVoices: List<ElevenLabsFemaleVoice> = emptyList(),
    userProfile: UserProfile?,
    accessStatus: AccessStatus,
    appConfig: AppConfig,
    autoSpeakHindi: Boolean,
    savedGeminiKey: String = "",
    savedUserName: String = "",
    onBack: () -> Unit,
    onSelectThemeKey: (String) -> Unit,
    onSelectEdgeLightingKey: (String) -> Unit,
    onToggleEdgeLightingAlwaysOn: (Boolean) -> Unit,
    onToggleFloatingOverlay: (Boolean) -> Unit,
    onSelectVoicePreset: (String) -> Unit,
    onPreviewVoice: (String) -> Unit,
    onToggleGirlfriendMode: (Boolean) -> Unit,
    onToggleAutonomousCharacter: (Boolean) -> Unit,
    onToggleVoiceFeatureActive: (Boolean) -> Unit,
    onToggleAlwaysActive24x7: (Boolean) -> Unit,
    onSelectAppLanguage: (String) -> Unit,
    onSelectUiLanguage: (String) -> Unit = {},
    onToggleVoiceGuardian: (Boolean) -> Unit,
    onSaveVoiceGuardianProfile: (String) -> Unit,
    onSelectVoiceGuardianSensitivity: (String) -> Unit,
    onToggleNotificationReader: (Boolean) -> Unit,
    onToggleCallScreening: (Boolean) -> Unit,
    onToggleCallScreeningBlockUnknown: (Boolean) -> Unit,
    onSaveCallScreeningVipNumbers: (String) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onRefreshLocation: () -> Unit,
    onReplayIntroAnimation: () -> Unit,
    onOpenGeminiKeySetup: () -> Unit,
    onSavePersonalGeminiKey: (String, String) -> Unit = { _, _ -> },
    onOpenAccessibilityGuide: () -> Unit,
    onClearChatHistory: () -> Unit,
    onOpenPremiumActivation: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onOpenCreatorStudio: () -> Unit = {},
    onSecretAdminTriggered: () -> Unit,
    onSignOut: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ui = remember(uiLanguage) { zaraUiStrings(uiLanguage) }
    var secretTapCount by remember { mutableIntStateOf(0) }
    var lastTapMs by remember { mutableLongStateOf(0L) }
    var isEnrollingVoice by remember { mutableStateOf(false) }
    var enrollProgress by remember { mutableFloatStateOf(0f) }
    var guardianStatusText by remember { mutableStateOf<String?>(null) }
    var pendingGuardianAction by remember { mutableStateOf<String?>(null) }
    var newMemberNameInput by remember { mutableStateOf("") }
    var vipInputText by remember(callScreeningVipNumbers) { mutableStateOf(callScreeningVipNumbers) }
    val lifecycleOwner = LocalLifecycleOwner.current
    var notifAccessGranted by remember { mutableStateOf(ZaraNotificationListenerService.isNotificationAccessEnabled(context)) }
    var callScreeningRoleGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ZaraCallScreeningService.isCallScreeningRoleHeld(context)
            } else false
        )
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notifAccessGranted = ZaraNotificationListenerService.isNotificationAccessEnabled(context)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    callScreeningRoleGranted = ZaraCallScreeningService.isCallScreeningRoleHeld(context)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val callScreeningRoleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            callScreeningRoleGranted = ZaraCallScreeningService.isCallScreeningRoleHeld(context)
            Toast.makeText(
                context,
                if (callScreeningRoleGranted) "Brsti Ai Call Screener চালু হয়ে গেছে!" else "Call Screener অনুমোদন করা হয়নি।",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val recordAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            Toast.makeText(context, "Voice Guardian ke liye Mic permission zaroori hai.", Toast.LENGTH_SHORT).show()
            pendingGuardianAction = null
            return@rememberLauncherForActivityResult
        }
        val action = pendingGuardianAction
        pendingGuardianAction = null
        if (action == "enroll") {
            val chosenName = newMemberNameInput.trim().ifBlank {
                val count = VoiceGuardianEngine.parseProfiles(voiceGuardianProfile).size
                if (count == 0) "Owner" else "Member ${count + 1}"
            }
            scope.launch {
                isEnrollingVoice = true
                enrollProgress = 0.5f
                guardianStatusText = "বোলুন / বলুন ($chosenName): 'Hey Brsti, yeh meri awaaz hai'..."
                val result = VoiceGuardianEngine.enrollNamedVoice(
                    context = context,
                    existingJson = voiceGuardianProfile,
                    personName = chosenName
                )
                enrollProgress = 1f
                isEnrollingVoice = false
                when (result) {
                    is VoiceEnrollResult.Success -> {
                        onSaveVoiceGuardianProfile(result.profileJson)
                        onToggleVoiceGuardian(true)
                        newMemberNameInput = ""
                        guardianStatusText = "✅ #${result.slot} ${result.memberName} — ভয়েস সেভ হয়েছে! (${VoiceGuardianEngine.parseProfiles(result.profileJson).size}/$MAX_VOICE_GUARDIAN_PROFILES)"
                    }
                    is VoiceEnrollResult.Failure -> {
                        guardianStatusText = result.message
                    }
                }
            }
        } else if (action == "verify") {
            scope.launch {
                isEnrollingVoice = true
                guardianStatusText = "बोलिए — 10m Far-Field वॉइस चेक हो रहा है..."
                val check = VoiceGuardianEngine.verifyLiveSpeaker(
                    context = context,
                    enrolledJson = voiceGuardianProfile,
                    sensitivity = voiceGuardianSensitivity
                )
                isEnrollingVoice = false
                guardianStatusText = when (check) {
                    is VoiceVerifyResult.Verified -> "✅ Recognized: #${check.slot} ${check.speakerName} (${(check.similarity * 100).toInt()}% match)"
                    is VoiceVerifyResult.Rejected -> "⛔ ${check.reason}"
                    is VoiceVerifyResult.AmbientNoiseIgnored -> "🔇 ${check.reason}"
                    is VoiceVerifyResult.Error -> "⚠️ ${check.message}"
                }
            }
        }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onRefreshLocation()
    }

    ZaraFullStageBackdrop(
        customCharacterPath = customCharacterPath,
        dimScrimAlpha = 0.72f
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top bar
            item(key = "settings_top_bar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("settings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(id = R.string.back_cd),
                            tint = TextPrimary
                        )
                    }
                    Text(
                        text = ui.settingsTitle,
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextPrimary
                    )
                }
            }

            // 1. 24x7 Always-Active Assistant + Auto-Sleep Standby + Offline Mode
            item(key = "settings_24x7_card") {
                StaggeredSettingsItem(index = 0) {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColors = listOf(EmeraldPulse, NeonCyan)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ui.bg24x7Title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = ui.bg24x7Desc,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                Switch(
                                    checked = alwaysActive24x7,
                                    onCheckedChange = onToggleAlwaysActive24x7,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = ObsidianDeep,
                                        checkedTrackColor = EmeraldPulse
                                    ),
                                    modifier = Modifier.testTag("settings_always_active_24x7_switch")
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ui.voiceSwitchTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = if (voiceFeatureActive) ui.handsFreeActive else ui.mutedSleeping,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (voiceFeatureActive) EmeraldPulse else SolarAmber
                                    )
                                }
                                Switch(
                                    checked = voiceFeatureActive,
                                    onCheckedChange = onToggleVoiceFeatureActive,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = ObsidianDeep,
                                        checkedTrackColor = NeonCyan
                                    ),
                                    modifier = Modifier.testTag("settings_voice_active_switch")
                                )
                            }

                            OutlinedButton(
                                onClick = onOpenAccessibilityGuide,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_full_mobile_control_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.65f))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SettingsAccessibility,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = ui.accessibilityBtn,
                                    color = NeonCyan,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }

            // 2. Smart Social & App Notification Reader Card (SUPER ADMIN ONLY)
            if (accessStatus.isAdmin) {
                item(key = "settings_notification_reader") {
                    StaggeredSettingsItem(index = 1) {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColors = if (notificationReaderEnabled) {
                                listOf(NeonCyan, Color(0xFF38BDF8))
                            } else {
                                listOf(SolarAmber, Color(0xFF64748B))
                            }
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = if (notificationReaderEnabled) {
                                                Icons.Default.NotificationsActive
                                            } else {
                                                Icons.Default.NotificationsOff
                                            },
                                            contentDescription = null,
                                            tint = if (notificationReaderEnabled) NeonCyan else SolarAmber,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Column {
                                            Text(
                                                text = when (uiLanguage.lowercase()) {
                                                    "en" -> "Incoming Message Reader (Admin Only)"
                                                    "hi" -> "मैसेज अलर्ट रीडर (केवल एडमिन)"
                                                    else -> "মেসেজ বলে দেওয়া (শুধু অ্যাডমিন)"
                                                },
                                                style = MaterialTheme.typography.titleMedium,
                                                color = TextPrimary
                                            )
                                            Text(
                                                text = when {
                                                    !notificationReaderEnabled -> when (uiLanguage.lowercase()) {
                                                        "en" -> "Paused / OFF — Brsti will stay silent when new messages arrive"
                                                        "hi" -> "बंद है — नए मैसेज आने पर बृष्टि अभी कुछ नहीं बोलेगी"
                                                        else -> "বন্ধ আছে — WhatsApp বা অন্য মেসেজ এলেও বৃষ্টি এখন কিছু বলবে না"
                                                    }
                                                    notifAccessGranted -> when (uiLanguage.lowercase()) {
                                                        "en" -> "Active for Admin — Announces incoming WhatsApp, Instagram, Facebook & Messenger messages"
                                                        "hi" -> "एडमिन के लिए चालू — WhatsApp, Instagram, Facebook और Messenger के नए मैसेज बोलकर बताएगी"
                                                        else -> "অ্যাডমিনের জন্য চালু — WhatsApp, Instagram, Facebook, Messenger মেসেজ এলেই অ্যাপ ও নাম বলে দেবে"
                                                    }
                                                    else -> when (uiLanguage.lowercase()) {
                                                        "en" -> "Switch is ON — Grant Notification Access below to activate (Admin only)"
                                                        "hi" -> "स्विच चालू है — नीचे से Notification Access दें (केवल एडमिन)"
                                                        else -> "সুইচ অন আছে — কাজ করার জন্য নিচের বাটনে Notification Access দিন (শুধু অ্যাডমিন)"
                                                    }
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = when {
                                                    !notificationReaderEnabled -> SolarAmber
                                                    notifAccessGranted -> EmeraldPulse
                                                    else -> TextSecondary
                                                }
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = notificationReaderEnabled,
                                        onCheckedChange = onToggleNotificationReader,
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = ObsidianDeep,
                                            checkedTrackColor = NeonCyan
                                        ),
                                        modifier = Modifier.testTag("settings_notification_reader_switch")
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { onToggleNotificationReader(!notificationReaderEnabled) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("settings_notification_reader_toggle_button"),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(
                                            1.dp,
                                            if (notificationReaderEnabled) CrimsonAlert.copy(alpha = 0.75f) else EmeraldPulse
                                        )
                                    ) {
                                        Icon(
                                            imageVector = if (notificationReaderEnabled) {
                                                Icons.Default.NotificationsOff
                                            } else {
                                                Icons.Default.NotificationsActive
                                            },
                                            contentDescription = null,
                                            tint = if (notificationReaderEnabled) CrimsonAlert else EmeraldPulse,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (notificationReaderEnabled) {
                                                when (uiLanguage.lowercase()) {
                                                    "en" -> "Turn OFF"
                                                    "hi" -> "बंद करें"
                                                    else -> "বন্ধ করুন"
                                                }
                                            } else {
                                                when (uiLanguage.lowercase()) {
                                                    "en" -> "Turn ON"
                                                    "hi" -> "चालू करें"
                                                    else -> "চালু করুন"
                                                }
                                            },
                                            color = if (notificationReaderEnabled) CrimsonAlert else EmeraldPulse,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp
                                        )
                                    }

                                    Button(
                                        onClick = {
                                            ZaraNotificationListenerService.openNotificationAccessSettings(context)
                                            notifAccessGranted = ZaraNotificationListenerService.isNotificationAccessEnabled(context)
                                        },
                                        modifier = Modifier
                                            .weight(1.25f)
                                            .height(48.dp)
                                            .testTag("settings_enable_notification_access_button"),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (notifAccessGranted) EmeraldPulse else NeonCyan,
                                            contentColor = ObsidianDeep
                                        )
                                    ) {
                                        Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (notifAccessGranted) {
                                                when (uiLanguage.lowercase()) {
                                                    "en" -> "Access ON ✓"
                                                    "hi" -> "Access चालू ✓"
                                                    else -> "Access চালু ✓"
                                                }
                                            } else {
                                                when (uiLanguage.lowercase()) {
                                                    "en" -> "Grant Access"
                                                    "hi" -> "Access दें"
                                                    else -> "Access চালু করুন"
                                                }
                                            },
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

             // 3. Smart AI Call Screener & VIP Call Forwarding Card
             item(key = "settings_call_screener") {
                 StaggeredSettingsItem(index = 2) {
                     GlassCard(
                         modifier = Modifier.fillMaxWidth(),
                         borderColors = listOf(ElectricViolet, Color(0xFFFF4D8D))
                     ) {
                         Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                             Row(
                                 modifier = Modifier.fillMaxWidth(),
                                 verticalAlignment = Alignment.CenterVertically,
                                 horizontalArrangement = Arrangement.SpaceBetween
                             ) {
                                 Row(
                                     verticalAlignment = Alignment.CenterVertically,
                                     horizontalArrangement = Arrangement.spacedBy(10.dp),
                                     modifier = Modifier.weight(1f)
                                 ) {
                                     Icon(
                                         imageVector = Icons.Default.Call,
                                         contentDescription = null,
                                         tint = Color(0xFFFF4D8D),
                                         modifier = Modifier.size(22.dp)
                                     )
                                     Column {
                                         Text(
                                             text = when (uiLanguage.lowercase()) {
                                                 "en" -> "Brsti Ai Call Screener & VIP Alerts"
                                                 "hi" -> "बृष्टि AI कॉल स्क्रीनर और VIP अलर्ट"
                                                 else -> "Brsti Ai Call Screener ও VIP কল অ্যালার্ট"
                                             },
                                             style = MaterialTheme.typography.titleMedium,
                                             color = TextPrimary
                                         )
                                         Text(
                                             text = when (uiLanguage.lowercase()) {
                                                 "en" -> "Announces callers aloud, prioritizes VIP calls, optionally filters unknown callers, and dials by voice"
                                                 "hi" -> "कॉल आने पर बृष्टि नाम बोलेगी, VIP कॉल रिंग करेगी और अनजान कॉल फ़िल्टर कर सकती है"
                                                 else -> "কল এলে বৃষ্টি কলারের নাম বলে দেবে, VIP জরুরি কল রিং করবে এবং চাইলে অজানা কল অটো-কাটবে"
                                             },
                                             style = MaterialTheme.typography.labelSmall,
                                             color = TextSecondary
                                         )
                                     }
                                 }
                                 Switch(
                                     checked = callScreeningEnabled,
                                     onCheckedChange = onToggleCallScreening,
                                     colors = SwitchDefaults.colors(
                                         checkedThumbColor = Color.White,
                                         checkedTrackColor = Color(0xFFFF4D8D)
                                     ),
                                     modifier = Modifier.testTag("settings_call_screening_switch")
                                 )
                             }

                             Row(
                                 modifier = Modifier.fillMaxWidth(),
                                 verticalAlignment = Alignment.CenterVertically,
                                 horizontalArrangement = Arrangement.SpaceBetween
                             ) {
                                 Column(modifier = Modifier.weight(1f)) {
                                     Text(
                                         text = when (uiLanguage.lowercase()) {
                                             "en" -> "Auto-reject unknown / non-VIP calls"
                                             "hi" -> "अनजान / Non-VIP कॉल ऑटो-रिजेक्ट करें"
                                             else -> "অজানা / Non-VIP কল অটো-রিজেক্ট করুন"
                                         },
                                         style = MaterialTheme.typography.titleSmall,
                                         color = TextPrimary
                                     )
                                     Text(
                                         text = when (uiLanguage.lowercase()) {
                                             "en" -> "When enabled, callers outside the VIP list below are blocked"
                                             "hi" -> "चालू होने पर नीचे VIP लिस्ट के बाहर की कॉल अपने आप कट जाएगी"
                                             else -> "চালু থাকলে নিচের VIP লিস্টের বাইরের অপ্রয়োজনীয় কল অটো কেটে যাবে"
                                         },
                                         style = MaterialTheme.typography.labelSmall,
                                         color = TextSecondary
                                     )
                                 }
                                 Switch(
                                     checked = callScreeningBlockUnknown,
                                     onCheckedChange = onToggleCallScreeningBlockUnknown,
                                     colors = SwitchDefaults.colors(
                                         checkedThumbColor = ObsidianDeep,
                                         checkedTrackColor = SolarAmber
                                     ),
                                     modifier = Modifier.testTag("settings_call_block_unknown_switch")
                                 )
                             }

                             OutlinedTextField(
                                 value = vipInputText,
                                 onValueChange = { vipInputText = it },
                                 label = {
                                     Text(
                                         when (uiLanguage.lowercase()) {
                                             "en" -> "VIP numbers or names (comma separated)"
                                             "hi" -> "VIP नंबर या नाम (कॉमा से अलग लिखें)"
                                             else -> "VIP / জরুরি নম্বর বা নাম (কমা দিয়ে লিখুন)"
                                         },
                                         fontSize = 12.sp
                                     )
                                 },
                                 placeholder = {
                                     Text(
                                         when (uiLanguage.lowercase()) {
                                             "en" -> "e.g. +9198..., Mom, Boss"
                                             "hi" -> "जैसे: 9811..., Mom, Boss"
                                             else -> "যেমন: 01712345678, Mom, Boss"
                                         },
                                         fontSize = 12.sp
                                     )
                                 },
                                 singleLine = true,
                                 colors = OutlinedTextFieldDefaults.colors(
                                     focusedBorderColor = NeonCyan,
                                     unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                                     focusedTextColor = TextPrimary,
                                     unfocusedTextColor = TextPrimary,
                                     focusedLabelColor = NeonCyan,
                                     unfocusedLabelColor = TextSecondary
                                 ),
                                 modifier = Modifier
                                     .fillMaxWidth()
                                     .testTag("settings_vip_numbers_input")
                             )

                             Row(
                                 modifier = Modifier.fillMaxWidth(),
                                 horizontalArrangement = Arrangement.spacedBy(8.dp)
                             ) {
                                 OutlinedButton(
                                     onClick = {
                                         onSaveCallScreeningVipNumbers(vipInputText)
                                         val msg = when (uiLanguage.lowercase()) {
                                             "en" -> "VIP list saved!"
                                             "hi" -> "VIP नंबर सेव हो गए!"
                                             else -> "VIP নম্বর সেভ হয়েছে!"
                                         }
                                         Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                     },
                                     modifier = Modifier
                                         .weight(1f)
                                         .height(48.dp)
                                         .testTag("settings_save_vip_button"),
                                     shape = RoundedCornerShape(12.dp),
                                     border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.65f))
                                 ) {
                                     Text(
                                         when (uiLanguage.lowercase()) {
                                             "en" -> "Save VIP"
                                             "hi" -> "VIP सेव करें"
                                             else -> "VIP সেভ করুন"
                                         },
                                         color = NeonCyan,
                                         fontSize = 12.5.sp
                                     )
                                 }

                                 Button(
                                     onClick = {
                                         if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                             val roleIntent = ZaraCallScreeningService.createRequestRoleIntent(context)
                                             if (roleIntent != null) {
                                                 callScreeningRoleLauncher.launch(roleIntent)
                                             } else {
                                                 val msg = when (uiLanguage.lowercase()) {
                                                     "en" -> "Select Brsti Ai in Default Caller ID & Spam settings."
                                                     "hi" -> "Default Caller ID & Spam ऐप में Brsti Ai चुनें।"
                                                     else -> "এই ডিভাইসে Default Caller ID & Spam অ্যাপ থেকে Brsti Ai বেছে নিন।"
                                                 }
                                                 Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                             }
                                         }
                                     },
                                     modifier = Modifier
                                         .weight(1.25f)
                                         .height(48.dp)
                                         .testTag("settings_activate_call_screener_button"),
                                     shape = RoundedCornerShape(12.dp),
                                     colors = ButtonDefaults.buttonColors(
                                         containerColor = if (callScreeningRoleGranted) EmeraldPulse else Color(0xFFFF4D8D),
                                         contentColor = if (callScreeningRoleGranted) ObsidianDeep else Color.White
                                     )
                                 ) {
                                     Text(
                                         text = if (callScreeningRoleGranted) {
                                             when (uiLanguage.lowercase()) {
                                                 "en" -> "Call Screener ON ✓"
                                                 "hi" -> "Call Screener चालू ✓"
                                                 else -> "Call Screener চালু ✓"
                                             }
                                         } else {
                                             when (uiLanguage.lowercase()) {
                                                 "en" -> "Enable Call Screener"
                                                 "hi" -> "Call Screener चालू करें"
                                                 else -> "Call Screener অন করুন"
                                             }
                                         },
                                         fontWeight = FontWeight.Bold,
                                         fontSize = 12.5.sp
                                     )
                                 }
                             }
                        }
                    }
                }
            }

            // 4. Character Moods Card (Girlfriend Mode is STRICTLY Admin-Only and completely hidden from regular users!)
            item(key = "settings_gf_card") {
                StaggeredSettingsItem(index = 3) {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColors = if (accessStatus.isAdmin) {
                            listOf(Color(0xFFFF4D8D), Color(0xFFEC4899))
                        } else {
                            listOf(NeonCyan, ElectricViolet)
                        }
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (accessStatus.isAdmin) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Favorite,
                                            contentDescription = null,
                                            tint = Color(0xFFFF4D8D),
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Column {
                                            Text(
                                                text = ui.girlfriendTitle,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = TextPrimary
                                            )
                                            Text(
                                                text = ui.girlfriendDesc,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                    Switch(
                                        checked = girlfriendMode,
                                        onCheckedChange = onToggleGirlfriendMode,
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = Color(0xFFFF4D8D)
                                        ),
                                        modifier = Modifier.testTag("settings_girlfriend_mode_switch")
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ui.autoMoodsTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = ui.autoMoodsDesc,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                Switch(
                                    checked = autonomousCharacter,
                                    onCheckedChange = onToggleAutonomousCharacter,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = ObsidianDeep,
                                        checkedTrackColor = NeonCyan
                                    ),
                                    modifier = Modifier.testTag("settings_autonomous_character_switch")
                                )
                            }
                        }
                    }
                }
            }

            // 5. App UI Text Language Selector (BN / EN / HI) — Independent of Zara's Cute Hindi Voice!
            item(key = "settings_ui_language_card") {
                StaggeredSettingsItem(index = 4) {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColors = listOf(ElectricViolet, NeonCyan)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Language,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = ui.uiLanguageTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = ui.uiLanguageDesc,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("bn" to "বাংলা", "en" to "English", "hi" to "हिंदी").forEach { (code, label) ->
                                    val selected = uiLanguage == code
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onSelectUiLanguage(code) },
                                        label = { Text(text = label, fontSize = 12.sp, maxLines = 1) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = NeonCyan,
                                            selectedLabelColor = ObsidianDeep,
                                            containerColor = Color.White.copy(alpha = 0.06f),
                                            labelColor = TextPrimary
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_ui_lang_$code")
                                    )
                                }
                            }

                            Text(
                                text = ui.voiceLanguageNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldPulse
                            )
                        }
                    }
                }
            }

            // 5B. Spoken AI Reply Language (Default Cute Hindi)
            item(key = "settings_language_card") {
                StaggeredSettingsItem(index = 4) {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColors = listOf(NeonCyan, EmeraldPulse)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Translate,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = when (uiLanguage.lowercase()) {
                                            "en" -> "Brsti Spoken Voice Language (Default: বাংলা)"
                                            "hi" -> "बृष्टि की बोलने की भाषा (डिफ़ॉल्ट: বাংলা)"
                                            else -> "বৃষ্টি'র কথা বলার ভাষা (ডিফল্ট: বাংলা)"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = when (uiLanguage.lowercase()) {
                                            "en" -> "Sweet Bangla female voice by default — switch anytime"
                                            "hi" -> "डिफ़ॉल्ट प्यारी बांग्ला लड़की की आवाज़ — आप कभी भी भाषा बदल सकते हैं"
                                            else -> "ডিফল্ট মিষ্টি বাংলা মেয়ে কণ্ঠ — চাইলে যেকোনো সময় ভাষা পাল্টাতে পারবেন"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val languages = listOf(
                                    "hi" to "हिंदी",
                                    "bn" to "বাংলা",
                                    "en" to "English",
                                    "hinglish" to "Hinglish"
                                )
                                languages.forEach { (code, label) ->
                                    val selected = appLanguage == code
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onSelectAppLanguage(code) },
                                        label = {
                                            Text(
                                                text = label,
                                                fontSize = 11.5.sp,
                                                maxLines = 1
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = NeonCyan,
                                            selectedLabelColor = ObsidianDeep,
                                            containerColor = Color.White.copy(alpha = 0.06f),
                                            labelColor = TextPrimary
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_lang_$code")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6. Voice Guardian Card (Up to 20 Named Voices + 10m Far-Field Noise Filter)
            item(key = "settings_voice_guardian") {
                StaggeredSettingsItem(index = 2) {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColors = listOf(EmeraldPulse, ElectricViolet)
                    ) {
                        val enrolledProfiles = remember(voiceGuardianProfile) {
                            VoiceGuardianEngine.parseProfiles(voiceGuardianProfile)
                        }
                        val isEnrolled = enrolledProfiles.isNotEmpty()
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Security,
                                        contentDescription = null,
                                        tint = EmeraldPulse,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "${ui.voiceGuardianTitle} (${enrolledProfiles.size}/20)",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = ui.voiceGuardianDesc,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isEnrolled) EmeraldPulse else TextSecondary
                                        )
                                    }
                                }
                                Switch(
                                    checked = voiceGuardianEnabled,
                                    onCheckedChange = { wantEnable ->
                                        if (wantEnable && !isEnrolled) {
                                            val msg = when (uiLanguage.lowercase()) {
                                                "en" -> "Save at least 1 voice first."
                                                "hi" -> "पहले कम से कम 1 आवाज़ सेव करें।"
                                                else -> "আগে অন্তত ১টি কণ্ঠ সেভ করুন।"
                                            }
                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        } else {
                                            onToggleVoiceGuardian(wantEnable)
                                        }
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = ObsidianDeep,
                                        checkedTrackColor = EmeraldPulse
                                    ),
                                    modifier = Modifier.testTag("settings_voice_guardian_switch")
                                )
                            }

                            OutlinedTextField(
                                value = newMemberNameInput,
                                onValueChange = { newMemberNameInput = it.take(28) },
                                label = {
                                    Text(
                                        when (uiLanguage.lowercase()) {
                                            "en" -> if (enrolledProfiles.isEmpty()) "Owner Name (#1)" else "Member Name (#${enrolledProfiles.size + 1})"
                                            "hi" -> if (enrolledProfiles.isEmpty()) "ओनर का नाम (#1)" else "सदस्य का नाम (#${enrolledProfiles.size + 1})"
                                            else -> if (enrolledProfiles.isEmpty()) "মালিকের নাম (#1)" else "সদস্যের নাম (#${enrolledProfiles.size + 1})"
                                        },
                                        fontSize = 12.sp
                                    )
                                },
                                placeholder = {
                                    Text(
                                        when (uiLanguage.lowercase()) {
                                            "en" -> "e.g. Me, Mom, Sister"
                                            "hi" -> "जैसे: मैं, माँ, बहन"
                                            else -> "যেমন: আমি, মা, বোন"
                                        },
                                        fontSize = 12.sp
                                    )
                                },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = EmeraldPulse,
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary,
                                    focusedLabelColor = EmeraldPulse,
                                    unfocusedLabelColor = TextSecondary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_voice_member_name_input")
                            )

                            if (isEnrollingVoice) {
                                LinearProgressIndicator(
                                    progress = { enrollProgress.coerceIn(0.05f, 1f) },
                                    modifier = Modifier.fillMaxWidth(),
                                    color = EmeraldPulse
                                )
                            }

                            if (!guardianStatusText.isNullOrBlank()) {
                                Text(
                                    text = guardianStatusText.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonCyan
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        if (!isEnrollingVoice && enrolledProfiles.size < MAX_VOICE_GUARDIAN_PROFILES) {
                                            pendingGuardianAction = "enroll"
                                            recordAudioLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    },
                                    enabled = !isEnrollingVoice && enrolledProfiles.size < MAX_VOICE_GUARDIAN_PROFILES,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("settings_enroll_voice_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldPulse,
                                        contentColor = ObsidianDeep
                                    )
                                ) {
                                    Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(ui.enrollVoiceBtn, fontSize = 12.sp)
                                }

                                if (isEnrolled) {
                                    OutlinedButton(
                                        onClick = {
                                            if (!isEnrollingVoice) {
                                                pendingGuardianAction = "verify"
                                                recordAudioLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            }
                                        },
                                        enabled = !isEnrollingVoice,
                                        modifier = Modifier.height(48.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f))
                                    ) {
                                        Text(ui.testVoiceBtn, color = NeonCyan, fontSize = 12.sp)
                                    }
                                }
                            }

                            if (isEnrolled) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    enrolledProfiles.forEach { member ->
                                        val isOwnerSlot = member.slot == 1
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color.White.copy(alpha = 0.06f))
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = if (isOwnerSlot) {
                                                    when (uiLanguage.lowercase()) {
                                                        "en" -> "#${member.slot} ${member.name} (Owner)"
                                                        "hi" -> "#${member.slot} ${member.name} (ओनर)"
                                                        else -> "#${member.slot} ${member.name} (মালিক)"
                                                    }
                                                } else "#${member.slot} ${member.name}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isOwnerSlot) EmeraldPulse else TextPrimary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(
                                                onClick = {
                                                    val updated = VoiceGuardianEngine.removeProfileAtSlot(voiceGuardianProfile, member.slot)
                                                    onSaveVoiceGuardianProfile(updated)
                                                    if (updated.isBlank()) onToggleVoiceGuardian(false)
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Remove voice",
                                                    tint = CrimsonAlert,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val sensLabels = when (uiLanguage.lowercase()) {
                                        "en" -> listOf("easy" to "10m Wide", "balanced" to "Balanced", "strict" to "Strict")
                                        "hi" -> listOf("easy" to "10m दूर", "balanced" to "संतुलित", "strict" to "सख्त")
                                        else -> listOf("easy" to "১০মি দূর", "balanced" to "ব্যালেন্সড", "strict" to "কঠোর")
                                    }
                                    sensLabels.forEach { (key, label) ->
                                        FilterChip(
                                            selected = voiceGuardianSensitivity == key,
                                            onClick = { onSelectVoiceGuardianSensitivity(key) },
                                            label = { Text(label, fontSize = 11.sp) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = EmeraldPulse,
                                                selectedLabelColor = ObsidianDeep
                                            ),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 7. Home Theme Color Picker Card
            item(key = "settings_theme_card") {
                StaggeredSettingsItem(index = 2) {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColors = listOf(Color(0xFFEC4899), ElectricViolet)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Palette,
                                    contentDescription = null,
                                    tint = Color(0xFFEC4899),
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = when (uiLanguage.lowercase()) {
                                            "en" -> "Home Theme Color"
                                            "hi" -> "होम थीम कलर (Theme Color)"
                                            else -> "হোম থিম কালার (Theme Color)"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = when (uiLanguage.lowercase()) {
                                            "en" -> "Soft Pink is default — switch colors anytime"
                                            "hi" -> "डिफ़ॉल्ट Soft Pink है — आप कभी भी अपनी पसंद का रंग चुन सकते हैं"
                                            else -> "ডিফল্ট Soft Pink — চাইলে যেকোনো সময় পছন্দের রঙ বেছে নিন"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                ZARA_THEME_PALETTES.forEach { option ->
                                    val selected = option.key == currentThemeKey
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onSelectThemeKey(option.key) }
                                            .padding(horizontal = 4.dp, vertical = 4.dp)
                                            .testTag("settings_theme_${option.key}")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(option.swatchColor)
                                                .border(
                                                    width = if (selected) 2.5.dp else 1.dp,
                                                    color = if (selected) Color.White else Color.White.copy(alpha = 0.35f),
                                                    shape = CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = option.displayName,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = option.displayName.split(" ").last(),
                                            fontSize = 10.5.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (selected) TextPrimary else TextSecondary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 8. RGB Edge Lighting + Floating Launcher Overlay Card
            item(key = "settings_rgb_card") {
                StaggeredSettingsItem(index = 2) {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColors = listOf(Color(0xFF00F5D4), Color(0xFFFF006E))
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.BrightnessHigh,
                                        contentDescription = null,
                                        tint = Color(0xFF00F5D4),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text(
                                            text = ui.galaxyColorTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = when (uiLanguage.lowercase()) {
                                                "en" -> "Change RGB Edge Lighting and Phone Launcher Galaxy colors together"
                                                "hi" -> "RGB एज लाइटिंग और फ़ोन लॉन्चर के गैलेक्सी रंग एक साथ बदलें"
                                                else -> "RGB এজ লাইটিং এবং ফোনের লঞ্চারের গ্যালাক্সি কালার একসাথে বদলান"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                }
                                Switch(
                                    checked = edgeLightingAlwaysOn,
                                    onCheckedChange = onToggleEdgeLightingAlwaysOn,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = ObsidianDeep,
                                        checkedTrackColor = NeonCyan
                                    ),
                                    modifier = Modifier.testTag("settings_edge_always_on_switch")
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                ZARA_EDGE_LIGHTING_PRESETS.forEach { preset ->
                                    val selected = preset.key == currentEdgeLightingKey
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onSelectEdgeLightingKey(preset.key) }
                                            .padding(horizontal = 3.dp, vertical = 4.dp)
                                            .testTag("settings_edge_${preset.key}")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(preset.previewColor)
                                                .border(
                                                    width = if (selected) 2.5.dp else 1.dp,
                                                    color = if (selected) Color.White else Color.White.copy(alpha = 0.35f),
                                                    shape = CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = preset.label,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = preset.label.split(" ").first(),
                                            fontSize = 10.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (selected) TextPrimary else TextSecondary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Layers,
                                        contentDescription = null,
                                        tint = Color(0xFFFF006E),
                                        modifier = Modifier.size(19.dp)
                                    )
                                    Column {
                                        Text(
                                            text = ui.galaxyOverlayTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = ui.galaxyOverlayDesc,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                }
                                Switch(
                                    checked = floatingOverlayEnabled,
                                    onCheckedChange = { wantOn ->
                                        if (wantOn && !Settings.canDrawOverlays(context)) {
                                            val overlayToast = when (uiLanguage.lowercase()) {
                                                "en" -> "Please allow 'Display over other apps', then turn this toggle ON."
                                                "hi" -> "कृपया 'Display over other apps' की अनुमति दें, फिर टॉगल चालू करें।"
                                                else -> "দয়া করে 'Display over other apps' Allow করুন, তারপর আবার চালু করুন।"
                                            }
                                            Toast.makeText(context, overlayToast, Toast.LENGTH_LONG).show()
                                            try {
                                                val intent = Intent(
                                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                                    Uri.parse("package:${context.packageName}")
                                                )
                                                context.startActivity(intent)
                                            } catch (_: Exception) {
                                            }
                                        } else {
                                            onToggleFloatingOverlay(wantOn)
                                        }
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = Color(0xFFFF006E)
                                    ),
                                    modifier = Modifier.testTag("settings_floating_overlay_switch")
                                )
                            }
                        }
                    }
                }
            }

            // 9. 5 Cute Female Voice Selector Card
            item(key = "settings_voices_card") {
                StaggeredSettingsItem(index = 2) {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColors = listOf(Color(0xFFEC4899), NeonCyan)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.RecordVoiceOver,
                                    contentDescription = null,
                                    tint = Color(0xFFEC4899),
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = ui.voicesCardTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = ui.voicesCardDesc,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }

                            ZARA_VOICE_PRESETS.forEach { preset ->
                                val selected = preset.key == currentVoicePresetKey
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (selected) NeonCyan.copy(alpha = 0.16f)
                                            else Color.White.copy(alpha = 0.04f)
                                        )
                                        .border(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) NeonCyan else Color.White.copy(alpha = 0.12f),
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable {
                                            onSelectVoicePreset(preset.key)
                                            val shortName = preset.displayName.substringBefore(" -")
                                            val previewLine = when (appLanguage.lowercase()) {
                                                "bn" -> "হাই! আমি $shortName বলছি, বলো আমার মিষ্টি মেয়ে কণ্ঠ তোমার কেমন লাগল?"
                                                "en" -> "Hi! This is $shortName speaking. Tell me, how do you like my sweet voice?"
                                                "hinglish" -> "Hi! Main $shortName bol rahi hoon, batao meri aawaz kaisi lagi?"
                                                else -> "हाय! मैं $shortName बोल रही हूँ, बताओ कैसी लगी मेरी आवाज़?"
                                            }
                                            onPreviewVoice(previewLine)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                        .testTag("settings_voice_${preset.key}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.GraphicEq,
                                            contentDescription = null,
                                            tint = if (selected) NeonCyan else Color(0xFFEC4899),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column {
                                            Text(
                                                text = preset.displayName,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = TextPrimary
                                            )
                                            Text(
                                                text = preset.subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = NeonCyan,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            // Extra Real Cute Female Voices (strictly zero male voices — works online & offline!)
                            if (elevenLabsFemaleVoices.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = when (uiLanguage.lowercase()) {
                                        "en" -> "More Real Cute Female Voices (${elevenLabsFemaleVoices.size})"
                                        "hi" -> "और असली प्यारी लड़की की आवाज़ें (${elevenLabsFemaleVoices.size})"
                                        else -> "আরও রিয়াল কিউট মেয়ে ভয়েস (${elevenLabsFemaleVoices.size})"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldPulse
                                )
                                Text(
                                    text = when (uiLanguage.lowercase()) {
                                        "en" -> "100% real cute female voices (zero male voices) · Works offline & online"
                                        "hi" -> "100% असली प्यारी लड़की की आवाज़ (कोई लड़के की आवाज़ नहीं) · ऑनलाइन व ऑफ़लाइन"
                                        else -> "১০০% রিয়াল কিউট মেয়ে ভয়েস (কোনো ছেলে ভয়েস নেই) · অনলাইন ও অফলাইন"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                                elevenLabsFemaleVoices.forEach { elVoice ->
                                    val elKey = "el:${elVoice.voiceId}|${elVoice.name}"
                                    val selected = currentVoicePresetKey == elKey
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(
                                                if (selected) EmeraldPulse.copy(alpha = 0.16f)
                                                else Color.White.copy(alpha = 0.04f)
                                            )
                                            .border(
                                                width = if (selected) 1.5.dp else 1.dp,
                                                color = if (selected) EmeraldPulse else Color.White.copy(alpha = 0.12f),
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                            .clickable {
                                                onSelectVoicePreset(elKey)
                                                val cleanVoiceName = elVoice.name.substringBefore(" (").trim()
                                                val previewLine = when (appLanguage.lowercase()) {
                                                    "bn" -> "হাই! আমি $cleanVoiceName বলছি, বলো আমার রিয়াল মিষ্টি মেয়ে কণ্ঠ কেমন লাগল?"
                                                    "en" -> "Hi! This is $cleanVoiceName speaking. How do you like my real female voice?"
                                                    "hinglish" -> "Hi! Main $cleanVoiceName bol rahi hoon, batao meri real cute aawaz kaisi lagi?"
                                                    else -> "हाय! मैं $cleanVoiceName बोल रही हूँ, बताओ मेरी असली प्यारी आवाज़ कैसी लगी?"
                                                }
                                                onPreviewVoice(previewLine)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                            .testTag("settings_el_voice_${elVoice.voiceId}"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.GraphicEq,
                                                contentDescription = null,
                                                tint = if (selected) EmeraldPulse else Color(0xFFEC4899),
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = elVoice.name,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = TextPrimary
                                                )
                                                Text(
                                                    text = "${elVoice.accent} • ${elVoice.description}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = TextSecondary,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Selected",
                                                tint = EmeraldPulse,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 10. Locked Zara Character Identity Card (permanently locked — no photo change allowed)
            item(key = "settings_character_locked_card") {
                StaggeredSettingsItem(index = 2) {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColors = listOf(NeonCyan, ElectricViolet)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            ZaraCharacterAvatar(
                                size = 76.dp,
                                isSpeaking = false,
                                isListening = false,
                                isThinking = false,
                                customCharacterPath = null
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.FaceRetouchingNatural,
                                        contentDescription = null,
                                        tint = NeonCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Brsti Ai Official Model",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                }
                                Text(
                                    text = when (uiLanguage.lowercase()) {
                                        "en" -> "Original animated Brsti model locked (Live Blink + Lip-Sync + Sleep Animation)"
                                        "hi" -> "ओरिजिनल एनिमेटेड बृष्टि मॉडल लॉक है (Live Blink + Lip-Sync + Sleep)"
                                        else -> "অরিজিনাল অ্যানিমেটেড বৃষ্টি ক্যারেক্টার মডেল লক করা আছে (Live Blink + Lip-Sync + Sleep Animation)"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // 11. Device & Plan Status Card
            item(key = "settings_device_card") {
                StaggeredSettingsItem(index = 2) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = userProfile?.displayName?.ifBlank { "Brsti User" } ?: "Brsti User",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            val profileEmail = userProfile?.email.orEmpty()
                            if (profileEmail.isNotBlank()) {
                                Text(
                                    text = profileEmail,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PhoneAndroid,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Device: ${userProfile?.deviceModel?.ifBlank { DeviceTelemetryHelper.getDeviceModelName() } ?: DeviceTelemetryHelper.getDeviceModelName()} ($deviceId)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary
                                )
                            }
                            if (autoUserId.isNotBlank()) {
                                Text(
                                    text = "Auto User ID: $autoUserId",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = EmeraldPulse
                                )
                            }

                            if (isSignedIn) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LocationOn,
                                            contentDescription = null,
                                            tint = EmeraldPulse,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = userProfile?.locationText?.ifBlank {
                                                when (uiLanguage.lowercase()) {
                                                    "en" -> "Location not updated"
                                                    "hi" -> "लोकेशन अपडेट नहीं है"
                                                    else -> "লোকেশন আপডেট হয়নি"
                                                }
                                            } ?: when (uiLanguage.lowercase()) {
                                                "en" -> "Location not updated"
                                                "hi" -> "लोकेशन अपडेट नहीं है"
                                                else -> "লোকেশন আপডেট হয়নি"
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                        },
                                        modifier = Modifier.testTag("refresh_location_button")
                                    ) {
                                        Text(
                                            when (uiLanguage.lowercase()) {
                                                "en" -> "Update"
                                                "hi" -> "अपडेट"
                                                else -> "আপডেট"
                                            },
                                            color = NeonCyan
                                        )
                                    }
                                }
                            }

                            val planLabel = when {
                                accessStatus.isAdmin -> when (uiLanguage.lowercase()) {
                                    "en" -> "Admin Account (Unlimited Access)"
                                    "hi" -> "एडमिन अकाउंट (अनलिमिटेड एक्सेस)"
                                    else -> "অ্যাডমিন অ্যাকাউন্ট (আনলিমিটেড অ্যাক্সেস)"
                                }
                                accessStatus.isPremium -> when (uiLanguage.lowercase()) {
                                    "en" -> "Brsti Ai Pro Active"
                                    "hi" -> "Brsti Ai Pro सक्रिय है"
                                    else -> "Brsti Ai Pro চালু আছে"
                                }
                                else -> when (uiLanguage.lowercase()) {
                                    "en" -> "Free Trial Remaining: ${formatCountdown(accessStatus.remainingSeconds)}"
                                    "hi" -> "फ्री ट्रायल शेष: ${formatCountdown(accessStatus.remainingSeconds)}"
                                    else -> "ফ্রি ট্রায়াল বাকি: ${formatCountdown(accessStatus.remainingSeconds)}"
                                }
                            }
                            Text(
                                text = planLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = when {
                                    accessStatus.isAdmin -> ElectricViolet
                                    accessStatus.isPremium -> SolarAmber
                                    else -> NeonCyan
                                }
                            )
                        }
                    }
                }
            }

            // 12. Admin Panel Entry (ONLY visible once Admin unlocked)
            if (accessStatus.isAdmin) {
                item(key = "settings_admin_card") {
                    StaggeredSettingsItem(index = 2) {
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenAdminPanel)
                                .testTag("admin_panel_entry_card"),
                            borderColors = listOf(ElectricViolet, NeonCyan)
                        ) {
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
                                    Icon(
                                        imageVector = Icons.Default.AdminPanelSettings,
                                        contentDescription = null,
                                        tint = NeonCyan,
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Column {
                                        Text(
                                            text = stringResource(id = R.string.admin_panel_title),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "Users, 6-Digit Codes, Plans, Bans, Voice Engine & Website Sync",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = NeonCyan
                                )
                            }
                        }
                    }
                }

                // 12B. Super Admin Exclusive AI Creator Studio (STRICTLY HIDDEN from regular users!)
                item(key = "settings_super_admin_creator_studio") {
                    StaggeredSettingsItem(index = 2) {
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenCreatorStudio)
                                .testTag("super_admin_creator_studio_card"),
                            borderColors = listOf(SolarAmber, Color(0xFFEC4899))
                        ) {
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
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = SolarAmber,
                                        modifier = Modifier.size(30.dp)
                                    )
                                    Column {
                                        Text(
                                            text = ui.superAdminStudioTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = SolarAmber
                                        )
                                        Text(
                                            text = ui.superAdminStudioDesc,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = SolarAmber
                                )
                            }
                        }
                    }
                }
            }

            // 13. Premium Section (ONLY non-admin non-premium)
            if (!accessStatus.isAdmin && !accessStatus.isPremium) {
                item(key = "settings_premium_card") {
                    StaggeredSettingsItem(index = 2) {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColors = listOf(SolarAmber, ElectricViolet)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.WorkspacePremium,
                                        contentDescription = null,
                                        tint = SolarAmber,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Brsti Ai Pro",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = SolarAmber
                                        )
                                        Text(
                                            text = when (uiLanguage.lowercase()) {
                                                "en" -> "Get a 6-digit license key from the website for unlimited AI access"
                                                "hi" -> "वेबसाइट से 6 अंकों का कोड लें और अनलिमिटेड AI एक्सेस पाएं"
                                                else -> "ওয়েবসাইট থেকে ৬-ডিজিটের কোড নিয়ে আনলিমিটেড AI ব্যবহার করুন"
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = onOpenPremiumActivation,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("settings_enter_code_button"),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = NeonCyan,
                                            contentColor = ObsidianDeep
                                        )
                                    ) {
                                        Text(
                                            when (uiLanguage.lowercase()) {
                                                "en" -> "Enter 6-Digit Key"
                                                "hi" -> "6-अंक कोड डालें"
                                                else -> "৬-ডিজিট কোড দিন"
                                            }
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            openExternalWebsite(context, appConfig.premiumWebsiteUrl, uiLanguage)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("settings_buy_website_button"),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SolarAmber,
                                            contentColor = ObsidianDeep
                                        )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Language,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.size(6.dp))
                                        Text(
                                            when (uiLanguage.lowercase()) {
                                                "en" -> "Open Website"
                                                "hi" -> "वेबसाइट खोलें"
                                                else -> "ওয়েবসাইট খুলুন"
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 13B. Personal Per-User Gemini API Key Card (direct Paste, Verify, Save & Clear)
            item(key = "settings_personal_gemini_key_card") {
                val cleanedSavedKey = remember(savedGeminiKey) { extractCleanGeminiApiKey(savedGeminiKey) }
                var personalKeyInput by remember(cleanedSavedKey) { mutableStateOf(cleanedSavedKey) }
                var personalNameInput by remember(savedUserName) { mutableStateOf(savedUserName) }
                var maskPersonalKey by remember { mutableStateOf(true) }
                var checkingPersonalKey by remember { mutableStateOf(false) }
                var keyCheckStatus by remember(cleanedSavedKey) {
                    mutableStateOf(
                        if (cleanedSavedKey.isNotBlank()) {
                            when (uiLanguage) {
                                "en" -> "Personal Gemini key active (AIza••••${cleanedSavedKey.takeLast(4)})."
                                "hi" -> "आपकी पर्सनल Gemini Key एक्टिव है (AIza••••${cleanedSavedKey.takeLast(4)})।"
                                else -> "আপনার নিজস্ব Gemini Key চালু আছে (AIza••••${cleanedSavedKey.takeLast(4)})।"
                            }
                        } else ""
                    )
                }

                StaggeredSettingsItem(index = 2) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VpnKey,
                                        contentDescription = null,
                                        tint = if (cleanedSavedKey.isNotBlank()) EmeraldPulse else NeonCyan
                                    )
                                    Text(
                                        text = when (uiLanguage) {
                                            "en" -> "Personal Gemini API Key"
                                            "hi" -> "अपनी Gemini API Key"
                                            else -> "আপনার নিজস্ব Gemini API Key"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(
                                            if (cleanedSavedKey.isNotBlank()) {
                                                EmeraldPulse.copy(alpha = 0.16f)
                                            } else {
                                                NeonCyan.copy(alpha = 0.14f)
                                            }
                                        )
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = if (cleanedSavedKey.isNotBlank()) {
                                            when (uiLanguage) {
                                                "en" -> "ACTIVE"
                                                "hi" -> "चालू"
                                                else -> "চালু আছে"
                                            }
                                        } else {
                                            when (uiLanguage) {
                                                "en" -> "CLOUD AI"
                                                "hi" -> "क्लाउड AI"
                                                else -> "ডিফল্ট AI"
                                            }
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (cleanedSavedKey.isNotBlank()) EmeraldPulse else NeonCyan
                                    )
                                }
                            }

                            Text(
                                text = when (uiLanguage) {
                                    "en" -> "Each user can paste their own free Google AI Studio key here so Brsti replies fast without sharing limits."
                                    "hi" -> "हर यूज़र अपनी अलग फ्री Gemini API Key यहाँ पेस्ट करके चला सकता है।"
                                    else -> "প্রতিটি ইউজার নিজের আলাদা ফ্রি Gemini API Key এখানে পেস্ট করলে নিজের ফোনে দ্রুত ও নির্বিঘ্নে কাজ করবে।"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )

                            OutlinedTextField(
                                value = personalNameInput,
                                onValueChange = { personalNameInput = it.take(40) },
                                singleLine = true,
                                label = {
                                    Text(
                                        when (uiLanguage) {
                                            "en" -> "Your Name (Optional)"
                                            "hi" -> "आपका नाम (वैकल्पिक)"
                                            else -> "আপনার নাম (ঐচ্ছিক)"
                                        }
                                    )
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary,
                                    focusedBorderColor = NeonCyan,
                                    unfocusedBorderColor = TextSecondary.copy(alpha = 0.4f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_personal_name_input")
                            )

                            OutlinedTextField(
                                value = personalKeyInput,
                                onValueChange = { raw ->
                                    personalKeyInput = extractCleanGeminiApiKey(raw)
                                },
                                singleLine = true,
                                label = {
                                    Text(
                                        when (uiLanguage) {
                                            "en" -> "Paste your Gemini API Key (AIza...)"
                                            "hi" -> "Gemini API Key पेस्ट करें (AIza...)"
                                            else -> "আপনার Gemini API Key পেস্ট করুন (AIza...)"
                                        }
                                    )
                                },
                                visualTransformation = if (maskPersonalKey) {
                                    PasswordVisualTransformation('•')
                                } else {
                                    VisualTransformation.None
                                },
                                trailingIcon = {
                                    IconButton(
                                        onClick = { maskPersonalKey = !maskPersonalKey },
                                        modifier = Modifier.testTag("settings_toggle_key_mask_btn")
                                    ) {
                                        Icon(
                                            imageVector = if (maskPersonalKey) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                            contentDescription = if (maskPersonalKey) "Show API Key" else "Hide API Key",
                                            tint = NeonCyan
                                        )
                                    }
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary,
                                    focusedBorderColor = NeonCyan,
                                    unfocusedBorderColor = TextSecondary.copy(alpha = 0.4f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_personal_key_input")
                            )

                            if (keyCheckStatus.isNotBlank()) {
                                Text(
                                    text = keyCheckStatus,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (keyCheckStatus.contains("❌")) CrimsonAlert else EmeraldPulse
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        openExternalWebsite(context, "https://aistudio.google.com/app/apikey")
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("settings_get_free_key_btn"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f))
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = null,
                                        tint = NeonCyan,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(
                                        text = when (uiLanguage) {
                                            "en" -> "Free Key"
                                            "hi" -> "फ्री Key लें"
                                            else -> "ফ্রি Key নিন"
                                        },
                                        color = TextPrimary,
                                        maxLines = 1
                                    )
                                }

                                Button(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        val rawClip = clipboard?.primaryClip?.takeIf { it.itemCount > 0 }
                                            ?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                                        val extracted = extractCleanGeminiApiKey(rawClip)
                                        if (extracted.length < 16) {
                                            Toast.makeText(
                                                context,
                                                when (uiLanguage) {
                                                    "en" -> "Clipboard has no valid Gemini key"
                                                    "hi" -> "क्लिपबोर्ड में सही Gemini Key नहीं मिली"
                                                    else -> "ক্লিপবোর্ডে সঠিক Gemini Key পাওয়া যায়নি"
                                                },
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            return@Button
                                        }
                                        personalKeyInput = extracted
                                        maskPersonalKey = true
                                        scope.launch {
                                            checkingPersonalKey = true
                                            keyCheckStatus = when (uiLanguage) {
                                                "en" -> "Verifying your Gemini API key..."
                                                "hi" -> "Key चेक हो रही है..."
                                                else -> "আপনার Key যাচাই করা হচ্ছে..."
                                            }
                                            val httpCode = withContext(Dispatchers.IO) {
                                                try {
                                                    val encoded = URLEncoder.encode(extracted, "UTF-8")
                                                    val url = URL("https://generativelanguage.googleapis.com/v1beta/models?pageSize=1&key=$encoded")
                                                    val conn = (url.openConnection() as HttpURLConnection).apply {
                                                        requestMethod = "GET"
                                                        connectTimeout = 7_000
                                                        readTimeout = 7_000
                                                    }
                                                    try { conn.responseCode } finally { conn.disconnect() }
                                                } catch (_: Exception) { -1 }
                                            }
                                            checkingPersonalKey = false
                                            when {
                                                httpCode in 200..299 || httpCode == 429 -> {
                                                    keyCheckStatus = "✅ " + when (uiLanguage) {
                                                        "en" -> "Key verified & saved!"
                                                        "hi" -> "Key सही है और सेव हो गई!"
                                                        else -> "Key সঠিক আছে এবং সেভ হয়েছে!"
                                                    }
                                                    onSavePersonalGeminiKey(extracted, personalNameInput.trim())
                                                }
                                                httpCode in listOf(400, 401, 403) -> {
                                                    keyCheckStatus = "❌ " + when (uiLanguage) {
                                                        "en" -> "Invalid Gemini key (HTTP $httpCode)"
                                                        "hi" -> "यह Key मान्य नहीं है (HTTP $httpCode)"
                                                        else -> "এই Key-টি সঠিক নয় (HTTP $httpCode)"
                                                    }
                                                }
                                                !ZaraOfflineBrain.isInternetAvailable(context) && extracted.startsWith("AIza") -> {
                                                    keyCheckStatus = "✅ " + when (uiLanguage) {
                                                        "en" -> "Saved offline — ready when internet connects."
                                                        "hi" -> "Key सेव हो गई!"
                                                        else -> "Key সেভ হয়েছে! নেট অন হলেই কাজ করবে।"
                                                    }
                                                    onSavePersonalGeminiKey(extracted, personalNameInput.trim())
                                                }
                                                else -> {
                                                    keyCheckStatus = "❌ " + when (uiLanguage) {
                                                        "en" -> "Could not verify key right now."
                                                        "hi" -> "अभी Key वेरिफाई नहीं हो सकी।"
                                                        else -> "এখন Key যাচাই করা যায়নি — আবার চেষ্টা করুন।"
                                                    }
                                                }
                                            }
                                        }
                                    },
                                    enabled = !checkingPersonalKey,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("settings_paste_key_btn"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ElectricViolet,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentPaste,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(
                                        text = when (uiLanguage) {
                                            "en" -> "Paste & Test"
                                            "hi" -> "पेस्ट व टेस्ट"
                                            else -> "পেস্ট ও সেভ"
                                        },
                                        maxLines = 1
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        val cleaned = extractCleanGeminiApiKey(personalKeyInput)
                                        if (cleaned.length < 16) {
                                            Toast.makeText(
                                                context,
                                                when (uiLanguage) {
                                                    "en" -> "Enter a valid AIza... Gemini key"
                                                    "hi" -> "सही AIza... Gemini Key डालें"
                                                    else -> "সঠিক 'AIza...' Gemini Key দিন"
                                                },
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            return@Button
                                        }
                                        scope.launch {
                                            checkingPersonalKey = true
                                            val httpCode = withContext(Dispatchers.IO) {
                                                try {
                                                    val encoded = URLEncoder.encode(cleaned, "UTF-8")
                                                    val url = URL("https://generativelanguage.googleapis.com/v1beta/models?pageSize=1&key=$encoded")
                                                    val conn = (url.openConnection() as HttpURLConnection).apply {
                                                        requestMethod = "GET"
                                                        connectTimeout = 7_000
                                                        readTimeout = 7_000
                                                    }
                                                    try { conn.responseCode } finally { conn.disconnect() }
                                                } catch (_: Exception) { -1 }
                                            }
                                            checkingPersonalKey = false
                                            if (httpCode in listOf(400, 401, 403)) {
                                                keyCheckStatus = "❌ " + when (uiLanguage) {
                                                    "en" -> "Rejected by Google (HTTP $httpCode)"
                                                    "hi" -> "Key अमान्य है (HTTP $httpCode)"
                                                    else -> "Key-টি সঠিক নয় (HTTP $httpCode)"
                                                }
                                            } else {
                                                keyCheckStatus = "✅ " + when (uiLanguage) {
                                                    "en" -> "Personal key saved!"
                                                    "hi" -> "पर्सनल Key सेव हो गई!"
                                                    else -> "আপনার নিজস্ব Key সেভ হয়েছে!"
                                                }
                                                onSavePersonalGeminiKey(cleaned, personalNameInput.trim())
                                            }
                                        }
                                    },
                                    enabled = !checkingPersonalKey,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("settings_save_key_btn"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = NeonCyan,
                                        contentColor = ObsidianDeep
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(
                                        text = when (uiLanguage) {
                                            "en" -> "Save Key"
                                            "hi" -> "Key सेव करें"
                                            else -> "Key সেভ করুন"
                                        },
                                        maxLines = 1
                                    )
                                }

                                if (cleanedSavedKey.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            personalKeyInput = ""
                                            keyCheckStatus = ""
                                            onSavePersonalGeminiKey("", personalNameInput.trim())
                                        },
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("settings_clear_key_btn"),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.65f))
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Remove key",
                                            tint = CrimsonAlert,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.size(4.dp))
                                        Text(
                                            text = when (uiLanguage) {
                                                "en" -> "Remove"
                                                "hi" -> "हटाएं"
                                                else -> "মুছুন"
                                            },
                                            color = CrimsonAlert,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 14. Voice, Gemini Key & Chat Preferences
            item(key = "settings_voice_chat_prefs") {
                StaggeredSettingsItem(index = 2) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = null,
                                        tint = NeonCyan
                                    )
                                    Column {
                                        Text(
                                            text = ui.autoSpeakTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = ui.autoSpeakDesc,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isElevenLabsActive) EmeraldPulse else TextSecondary
                                        )
                                    }
                                }
                                Switch(
                                    checked = autoSpeakHindi,
                                    onCheckedChange = onToggleAutoSpeak,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = ObsidianDeep,
                                        checkedTrackColor = NeonCyan
                                    ),
                                    modifier = Modifier.testTag("auto_speak_switch")
                                )
                            }

                            OutlinedButton(
                                onClick = onClearChatHistory,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("clear_chat_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteSweep,
                                    contentDescription = null,
                                    tint = NeonCyan
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(ui.clearChatBtn, color = TextPrimary)
                            }

                            OutlinedButton(
                                onClick = onOpenGeminiKeySetup,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("open_gemini_key_setup_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VpnKey,
                                    contentDescription = null,
                                    tint = NeonCyan
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(ui.geminiKeyBtn, color = TextPrimary)
                            }

                            OutlinedButton(
                                onClick = onOpenAccessibilityGuide,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("open_accessibility_guide_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.55f))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SettingsAccessibility,
                                    contentDescription = null,
                                    tint = NeonCyan
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(ui.accessibilityBtn, color = TextPrimary)
                            }

                            if (accessStatus.isAdmin) {
                                OutlinedButton(
                                    onClick = onReplayIntroAnimation,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("replay_intro_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.6f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = ElectricViolet
                                    )
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text(
                                        when (uiLanguage.lowercase()) {
                                            "en" -> "Replay First-Launch Intro"
                                            "hi" -> "फर्स्ट-लॉन्च इन्ट्रो प्रीव्यू देखें"
                                            else -> "ফার্স্ট-লঞ্চ ইন্ট্রো প্রিভিউ দেখুন"
                                        },
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 15. Sign Out ONLY shown to verified Super Admin
            if (isSignedIn && accessStatus.isAdmin) {
                item(key = "settings_sign_out") {
                    StaggeredSettingsItem(index = 2) {
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("settings_sign_out_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.7f))
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = null,
                                tint = CrimsonAlert
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = stringResource(id = R.string.sign_out),
                                style = MaterialTheme.typography.titleMedium,
                                color = CrimsonAlert
                            )
                        }
                    }
                }
            }

            // 16. Discreet Version Footer — 7-tap Secret Admin Gate
            item(key = "settings_footer") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            val now = System.currentTimeMillis()
                            if (now - lastTapMs > 3800L) {
                                secretTapCount = 1
                            } else {
                                secretTapCount += 1
                            }
                            lastTapMs = now
                            if (secretTapCount >= 7) {
                                secretTapCount = 0
                                onSecretAdminTriggered()
                            }
                        }
                        .padding(vertical = 10.dp)
                        .testTag("settings_version_footer"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "v5.3.0 · Brsti Ai",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
