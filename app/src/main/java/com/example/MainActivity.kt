package com.example

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.DeviceTelemetryHelper
import com.example.data.ElevenLabsFemaleVoice
import com.example.data.HindiSpeechInputController
import com.example.data.HindiVoiceController
import com.example.data.UiState
import com.example.data.VoiceGuardianEngine
import com.example.data.VoiceVerifyResult
import com.example.data.ZaraAiEngine
import com.example.data.ZaraDeviceCommandHelper
import com.example.data.ZaraFirestoreRepository
import com.example.data.ZaraLiveVoiceSync
import com.example.data.ZaraPreferences
import com.example.data.extractCleanGeminiApiKey
import com.example.data.resolveVoicePreset
import com.example.firebase.attemptAutoSignIn
import com.example.firebase.authStateFlow
import com.example.firebase.configureAppCheck
import com.example.firebase.signOutUser
import com.example.service.ZaraBootReceiver
import com.example.service.ZaraFloatingOverlayService
import com.example.ui.AdminPanelScreen
import com.example.ui.BannedAccountScreen
import com.example.ui.DailyLimitReachedPopup
import com.example.ui.FeatureLockedScreen
import com.example.ui.FirstLaunchIntroScreen
import com.example.ui.HighGraphicsBackdrop
import com.example.ui.RgbEdgeLightingOverlay
import com.example.ui.SecretAdminGateScreen
import com.example.ui.ServerShutdownScreen
import com.example.ui.SettingsScreen
import com.example.ui.SuperAdminCreatorStudioScreen
import com.example.ui.ZaraAboutScreen
import com.example.ui.ZaraAccessibilityGuideScreen
import com.example.ui.ZaraAppOrbitScreen
import com.example.ui.ZaraEducationHubScreen
import com.example.ui.ZaraGameZoneScreen
import com.example.ui.ZaraHomeShell
import com.example.ui.ZaraLicenseScreen
import com.example.ui.ZaraLiveVideoCallScreen
import com.example.ui.ZaraNotificationsScreen
import com.example.ui.ZaraPhotoStudioScreen
import com.example.ui.ZaraPrivacyPolicyScreen
import com.example.ui.ZaraVideoStudioScreen
import com.example.ui.openExternalWebsite
import com.example.ui.resolveZaraHomePalette
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ZaraAiTheme
import com.example.viewmodel.AdminViewModel
import com.example.viewmodel.ZaraMainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private enum class ZaraRoute {
    HOME_SHELL,
    LIVE_VIDEO_CALL,
    APP_ORBIT,
    PHOTO_STUDIO,
    VIDEO_STUDIO,
    EDUCATION_HUB,
    SETTINGS,
    LICENSE,
    GAME_ZONE,
    ABOUT,
    PRIVACY,
    NOTIFICATIONS,
    ACCESSIBILITY,
    FEATURE_LOCKED,
    GEMINI_KEY_SETUP,
    SECRET_ADMIN_GATE,
    ADMIN_PANEL,
    CREATOR_STUDIO
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before Compose or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                Color.Transparent.toArgb(),
                Color.Transparent.toArgb()
            ),
            navigationBarStyle = SystemBarStyle.auto(
                Color.Transparent.toArgb(),
                Color.Transparent.toArgb()
            )
        )

        setContent {
            ZaraAiTheme {
                ZaraAppRoot()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        ZaraFloatingOverlayService.setForegroundAppVisible(true)
    }

    override fun onPause() {
        super.onPause()
        ZaraFloatingOverlayService.setForegroundAppVisible(false)
    }
}

@Composable
private fun ZaraAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preferences = remember(context) { ZaraPreferences(context) }
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val introSeen by preferences.introSeenFlow.collectAsStateWithLifecycle(initialValue = null)
    val customCharacterPath by preferences.customCharacterPathFlow.collectAsStateWithLifecycle(initialValue = null)
    val savedGeminiKey by preferences.userGeminiApiKeyFlow.collectAsStateWithLifecycle(initialValue = "")
    val homeThemeColorKey by preferences.homeThemeColorFlow.collectAsStateWithLifecycle(initialValue = "pink")
    val edgeLightingStyle by preferences.edgeLightingStyleFlow.collectAsStateWithLifecycle(initialValue = "rainbow")
    val edgeLightingAlwaysOn by preferences.edgeLightingAlwaysOnFlow.collectAsStateWithLifecycle(initialValue = false)
    val voicePresetKey by preferences.voicePresetFlow.collectAsStateWithLifecycle(initialValue = "nanachan")
    val appLanguage by preferences.appLanguageFlow.collectAsStateWithLifecycle(initialValue = "bn")
    val elevenLabsApiKey by preferences.elevenLabsApiKeyFlow.collectAsStateWithLifecycle(initialValue = "")
    val elevenLabsVoiceId by preferences.elevenLabsVoiceIdFlow.collectAsStateWithLifecycle(initialValue = "")
    val currentUser by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    LaunchedEffect(Unit) {
        preferences.ensurePerDeviceDefaultVoice(DeviceTelemetryHelper.getStableDeviceId(context))
    }

    // Silently reconnect any returning Google session in the background without ever showing a login screen
    LaunchedEffect(introSeen) {
        if (introSeen == true && Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val savedUserName by preferences.userDisplayNameFlow.collectAsStateWithLifecycle(initialValue = "")

    when (introSeen) {
        null -> {
            HighGraphicsBackdrop {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = NeonCyan)
                }
            }
        }

        false -> {
            // Plays ONLY on fresh install or after Clear Data; skipped automatically on 2nd launch onward
            FirstLaunchIntroScreen(
                customCharacterPath = customCharacterPath,
                existingGeminiKey = savedGeminiKey,
                existingUserName = savedUserName,
                elevenLabsApiKey = elevenLabsApiKey,
                elevenLabsVoiceId = "",
                voicePresetKey = voicePresetKey,
                appLanguage = appLanguage,
                onSaveUserName = { enteredName ->
                    scope.launch { preferences.saveUserDisplayName(enteredName) }
                },
                onSaveGeminiKey = { enteredKey ->
                    scope.launch {
                        val cleanedKey = if (enteredKey.isBlank()) "" else extractCleanGeminiApiKey(enteredKey)
                        preferences.saveUserGeminiApiKey(cleanedKey)
                        if (cleanedKey.isNotBlank()) {
                            val autoId = preferences.ensureAutoUserId()
                            val sessionId = preferences.ensureInstallSessionId()
                            val phoneName = DeviceTelemetryHelper.getDeviceModelName()
                            val stableId = DeviceTelemetryHelper.getStableDeviceId(context)
                            val locText = DeviceTelemetryHelper.fetchLiveLocationText(context)
                            val latestName = preferences.userDisplayNameFlow.first().trim()
                            val chosenName = latestName.ifBlank { "$phoneName ($autoId)" }
                            val dbId = context.getString(R.string.firestore_database_id)
                            val repo = ZaraFirestoreRepository(FirebaseFirestore.getInstance(dbId))
                            repo.upsertDeviceSession(
                                deviceId = stableId,
                                installSessionId = sessionId,
                                displayName = chosenName,
                                phoneModel = phoneName,
                                locationText = locText,
                                selectedVoice = resolveVoicePreset(voicePresetKey).displayName,
                                hasGeminiKey = true
                            )
                        }
                    }
                },
                onIntroFinished = {
                    scope.launch { preferences.markIntroSeen() }
                }
            )
        }

        true -> {
            // NO LOGIN PAGE for regular users — goes directly into Soft-Pink Zara Home Shell!
            val uidKey = currentUser?.uid ?: "guest_local_session"
            key(uidKey) {
                ZaraMainExperience(
                    currentUserId = currentUser?.uid,
                    currentUserEmail = currentUser?.email.orEmpty(),
                    customCharacterPath = customCharacterPath,
                    homeThemeColorKey = homeThemeColorKey,
                    edgeLightingStyle = edgeLightingStyle,
                    edgeLightingAlwaysOn = edgeLightingAlwaysOn,
                    voicePresetKey = voicePresetKey,
                    elevenLabsApiKey = elevenLabsApiKey,
                    elevenLabsVoiceId = elevenLabsVoiceId,
                    preferences = preferences
                )
            }
        }
    }
}

@Composable
private fun ZaraMainExperience(
    currentUserId: String?,
    currentUserEmail: String,
    customCharacterPath: String?,
    homeThemeColorKey: String,
    edgeLightingStyle: String,
    edgeLightingAlwaysOn: Boolean,
    voicePresetKey: String,
    elevenLabsApiKey: String,
    elevenLabsVoiceId: String,
    preferences: ZaraPreferences
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val stableDeviceId = remember(context) { DeviceTelemetryHelper.getStableDeviceId(context) }
    val activePalette = remember(homeThemeColorKey) { resolveZaraHomePalette(homeThemeColorKey) }

    val vmKey = currentUserId ?: "guest_local_vm"
    val mainViewModel: ZaraMainViewModel = viewModel(
        key = vmKey,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ZaraMainViewModel(
                    appContext = app.applicationContext,
                    repository = ZaraFirestoreRepository(db),
                    aiEngine = ZaraAiEngine(),
                    preferences = ZaraPreferences(app),
                    currentUserId = currentUserId,
                    currentUserEmail = currentUserEmail
                )
            }
        }
    )

    val voiceController = remember(context) { HindiVoiceController(context) }
    val speechInputController = remember(context) { HindiSpeechInputController(context) }
    var elevenLabsFemaleVoices by remember { mutableStateOf<List<ElevenLabsFemaleVoice>>(emptyList()) }

    DisposableEffect(Unit) {
        onDispose {
            voiceController.release()
            speechInputController.stopListening()
        }
    }

    val userProfileState by mainViewModel.userProfileState.collectAsStateWithLifecycle()
    val accessStatus by mainViewModel.accessStatus.collectAsStateWithLifecycle()
    val appConfig by mainViewModel.appConfig.collectAsStateWithLifecycle()

    val effectiveElevenLabsApiKey = appConfig.cloudElevenLabsApiKey.ifBlank { elevenLabsApiKey }
    val effectiveElevenLabsVoiceId = ""

    // Automatically generate a clean User ID and independent per-device female voice!
    LaunchedEffect(Unit) {
        preferences.ensurePerDeviceDefaultVoice(stableDeviceId)
        mainViewModel.ensureAutoUserIdForKey()
    }

    // Sync Admin/Cloud ElevenLabs API key ONLY (never override each device's chosen female voice!)
    LaunchedEffect(effectiveElevenLabsApiKey) {
        voiceController.configureElevenLabs(effectiveElevenLabsApiKey, "")
        if (appConfig.cloudElevenLabsApiKey.isNotBlank() &&
            (appConfig.cloudElevenLabsApiKey != elevenLabsApiKey || elevenLabsVoiceId.isNotBlank())
        ) {
            preferences.saveElevenLabsConfig(appConfig.cloudElevenLabsApiKey, "")
        }
        elevenLabsFemaleVoices = voiceController.fetchElevenLabsFemaleVoices()
    }

    LaunchedEffect(voicePresetKey) {
        voiceController.applyVoicePreset(voicePresetKey)
    }
    val messagesState by mainViewModel.messagesState.collectAsStateWithLifecycle()
    val streamingReply by mainViewModel.streamingReply.collectAsStateWithLifecycle()
    val isGenerating by mainViewModel.isGenerating.collectAsStateWithLifecycle()
    val aiError by mainViewModel.aiError.collectAsStateWithLifecycle()
    val autoSpeakHindi by mainViewModel.autoSpeakHindi.collectAsStateWithLifecycle()
    val memories by mainViewModel.memories.collectAsStateWithLifecycle()
    val autoRemember by mainViewModel.autoRemember.collectAsStateWithLifecycle()
    val girlfriendMode by mainViewModel.girlfriendMode.collectAsStateWithLifecycle()
    val appLanguage by mainViewModel.appLanguage.collectAsStateWithLifecycle()
    val uiLanguage by mainViewModel.uiLanguage.collectAsStateWithLifecycle()
    val adminLanguage by mainViewModel.adminLanguage.collectAsStateWithLifecycle()
    val autoUserId by mainViewModel.autoUserId.collectAsStateWithLifecycle()
    val voiceGuardianEnabled by mainViewModel.voiceGuardianEnabled.collectAsStateWithLifecycle()
    val voiceGuardianProfile by mainViewModel.voiceGuardianProfile.collectAsStateWithLifecycle()
    val voiceGuardianSensitivity by mainViewModel.voiceGuardianSensitivity.collectAsStateWithLifecycle()
    val floatingOverlayEnabled by mainViewModel.floatingOverlayEnabled.collectAsStateWithLifecycle()
    val autonomousCharacter by mainViewModel.autonomousCharacter.collectAsStateWithLifecycle()
    val voiceFeatureActive by mainViewModel.voiceFeatureActive.collectAsStateWithLifecycle()
    val alwaysActive24x7 by mainViewModel.alwaysActive24x7.collectAsStateWithLifecycle()
    val notificationReaderEnabled by mainViewModel.notificationReaderEnabled.collectAsStateWithLifecycle()
    val callScreeningEnabled by mainViewModel.callScreeningEnabled.collectAsStateWithLifecycle()
    val callScreeningBlockUnknown by mainViewModel.callScreeningBlockUnknown.collectAsStateWithLifecycle()
    val callScreeningVipNumbers by mainViewModel.callScreeningVipNumbers.collectAsStateWithLifecycle()
    val codeRedeeming by mainViewModel.codeRedeeming.collectAsStateWithLifecycle()
    val codeStatusMessage by mainViewModel.codeStatusMessage.collectAsStateWithLifecycle()

    val isSpeaking by voiceController.isSpeaking.collectAsStateWithLifecycle()
    val isListening by speechInputController.isListening.collectAsStateWithLifecycle()
    val wakeEventTick by ZaraLiveVoiceSync.wakeEventTick.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    // Re-check microphone permission whenever user returns to app (e.g. from Settings or permission prompt)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasMicPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var currentRoute by remember { mutableStateOf(ZaraRoute.HOME_SHELL) }
    var lockedFeatureTitle by remember { mutableStateOf("Brsti Pro Feature") }
    var voiceInputError by remember { mutableStateOf<String?>(null) }
    var showLimitPopup by remember { mutableStateOf(false) }
    var autoListenRetryTick by remember { mutableIntStateOf(0) }
    var greetedOnLaunch by remember { mutableStateOf(false) }
    var autoRequestedMic by remember { mutableStateOf(false) }
    var autoRequestedLocation by remember { mutableStateOf(false) }
    val savedGeminiKeyMain by preferences.userGeminiApiKeyFlow.collectAsStateWithLifecycle(initialValue = "")
    val savedDisplayNameMain by preferences.userDisplayNameFlow.collectAsStateWithLifecycle(initialValue = "")

    val autoLocationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            scope.launch {
                val deviceModel = "${DeviceTelemetryHelper.getDeviceModelName()} [$stableDeviceId]"
                val locText = DeviceTelemetryHelper.fetchLiveLocationText(context)
                mainViewModel.updateLiveLocation(deviceModel, locText)
            }
        }
    }

    val autoMicPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            autoListenRetryTick++
        }
    }

    // Dismiss boot reconnect reminder as soon as the app opens once
    LaunchedEffect(Unit) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.cancel(ZaraBootReceiver.BOOT_NOTIFICATION_ID)
    }

    // Automatically request Mic permission on first Home open so user can talk immediately without clicking any button!
    LaunchedEffect(currentRoute, hasMicPermission) {
        if (currentRoute == ZaraRoute.HOME_SHELL && !hasMicPermission && !autoRequestedMic) {
            autoRequestedMic = true
            delay(450L)
            autoMicPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else if (
            currentRoute == ZaraRoute.HOME_SHELL &&
            hasMicPermission &&
            !autoRequestedLocation &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED
        ) {
            autoRequestedLocation = true
            delay(1800L)
            autoLocationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    // Keep TTS language, personal Gemini voice key & romantic girlfriend voice tone synced
    LaunchedEffect(savedGeminiKeyMain) {
        voiceController.configureGeminiApiKey(savedGeminiKeyMain)
    }
    LaunchedEffect(appLanguage) {
        voiceController.setLanguage(appLanguage)
    }
    LaunchedEffect(girlfriendMode) {
        voiceController.setGirlfriendMode(girlfriendMode)
    }

    // Instant cute female greeting on app open (first time entering Home) — no button tap needed!
    LaunchedEffect(
        currentRoute,
        hasMicPermission,
        voiceFeatureActive,
        autoSpeakHindi,
        accessStatus.isTrialExpired,
        accessStatus.isServerShutdown,
        accessStatus.isBanned
    ) {
        if (
            !greetedOnLaunch &&
            currentRoute == ZaraRoute.HOME_SHELL &&
            hasMicPermission &&
            voiceFeatureActive &&
            autoSpeakHindi &&
            !accessStatus.isTrialExpired &&
            !accessStatus.isServerShutdown &&
            !accessStatus.isBanned
        ) {
            greetedOnLaunch = true
            delay(500L)
            val greetLine = when (appLanguage.lowercase()) {
                "bn" -> if (girlfriendMode) "হাই জান, আমি বৃষ্টি বলছি। বলো, আজ আমি তোমার জন্য কী করব?"
                else "হাই, আমি বৃষ্টি বলছি। বলো, আজ আমি তোমার কীভাবে সাহায্য করতে পারি?"
                "en" -> if (girlfriendMode) "Hi baby, Brsti is right here with you. Tell me what you want to talk about today."
                else "Hi, I am Brsti. Go ahead and speak, I am listening to you right now."
                "hinglish" -> if (girlfriendMode) "Hi jaan, main Brsti bol rahi hoon. Batao, aaj kya baat karni hai?"
                else "Hi, main Brsti bol rahi hoon. Bolo, aaj main tumhari kya madad karoon?"
                else -> if (girlfriendMode) "हाय जान, मैं बृष्टि बोल रही हूँ। बताओ, आज मुझसे क्या बात करनी है?"
                else "हाय, मैं बृष्टि बोल रही हूँ। बोलो, आज मैं तुम्हारी क्या मदद करूँ?"
            }
            voiceController.speakHindi(greetLine)
        }
    }

    // Wake Zara automatically whenever the user calls "Zara" aloud while she is sleeping!
    LaunchedEffect(wakeEventTick) {
        if (wakeEventTick > 0L && !voiceFeatureActive) {
            mainViewModel.setVoiceFeatureActive(true)
        }
    }

    // Tell background 24x7 wake-word listener when manual foreground mic/TTS is busy or Zara is sleeping
    LaunchedEffect(isListening, isSpeaking) {
        ZaraFloatingOverlayService.setForegroundMicBusy(isListening || isSpeaking)
    }
    LaunchedEffect(voiceFeatureActive) {
        ZaraFloatingOverlayService.setForegroundCharacterSleeping(!voiceFeatureActive)
    }

    // Self-Healing Hands-Free Instant Talking on Home Open:
    // As soon as Mic permission is granted & Zara is unmuted, auto-listen continuously without requiring a mic tap!
    // Tapping Mute (voiceFeatureActive = false) immediately stops listening & pauses daily limit timer.
    LaunchedEffect(
        currentRoute,
        hasMicPermission,
        voiceFeatureActive,
        isListening,
        isSpeaking,
        isGenerating,
        accessStatus.isTrialExpired,
        accessStatus.isServerShutdown,
        accessStatus.isBanned,
        voiceGuardianEnabled,
        autoListenRetryTick
    ) {
        val guardianActive = voiceGuardianEnabled && VoiceGuardianEngine.isProfileEnrolled(voiceGuardianProfile)
        if (
            currentRoute == ZaraRoute.HOME_SHELL &&
            hasMicPermission &&
            voiceFeatureActive &&
            !isListening &&
            !isSpeaking &&
            !isGenerating &&
            !accessStatus.isTrialExpired &&
            !accessStatus.isServerShutdown &&
            !accessStatus.isBanned &&
            !guardianActive
        ) {
            delay(750L)
            if (
                currentRoute == ZaraRoute.HOME_SHELL &&
                voiceFeatureActive &&
                !voiceController.isSpeaking.value &&
                !speechInputController.isListening.value &&
                !isGenerating
            ) {
                speechInputController.startListening(
                    languageCode = appLanguage,
                    onResult = { spokenText ->
                        if (spokenText.isNotBlank()) {
                            // Forward to command/AI pipeline directly
                            val cmdResult = ZaraDeviceCommandHelper.tryExecuteDeviceCommand(
                                context = context,
                                rawText = spokenText,
                                languageCode = appLanguage,
                                girlfriendMode = girlfriendMode
                            )
                            if (cmdResult.handled) {
                                mainViewModel.recordDeviceCommandExchange(spokenText, cmdResult.replyText)
                                if (autoSpeakHindi) voiceController.speakHindi(cmdResult.replyText)
                            } else {
                                mainViewModel.sendMessage(
                                    rawPrompt = spokenText,
                                    languageCode = appLanguage,
                                    gfMode = girlfriendMode
                                ) { reply ->
                                    if (autoSpeakHindi) voiceController.speakHindi(reply)
                                }
                            }
                        } else {
                            scope.launch {
                                delay(700L)
                                autoListenRetryTick++
                            }
                        }
                    },
                    onError = {
                        // Self-healing auto-retry so hands-free listening NEVER dies on silence, timeout, or offline switch!
                        scope.launch {
                            delay(1000L)
                            autoListenRetryTick++
                        }
                    }
                )
            }
        }
    }

    // Keep selected voice telemetry synced for Admin Panel visibility
    LaunchedEffect(voicePresetKey, currentUserId) {
        val presetName = resolveVoicePreset(voicePresetKey).displayName
        mainViewModel.updateSelectedVoice(presetName)
    }

    // Sync 24x7 Always-Active Wake-Word Background Assistant + Floating RGB Overlay:
    // Stays ON continuously in the background once Microphone permission is granted,
    // even if Zara is in sleep standby, until explicitly turned OFF inside the app!
    LaunchedEffect(
        alwaysActive24x7,
        hasMicPermission,
        floatingOverlayEnabled,
        edgeLightingStyle,
        appLanguage,
        girlfriendMode,
        voicePresetKey,
        effectiveElevenLabsApiKey,
        savedGeminiKeyMain,
        accessStatus.isTrialExpired
    ) {
        val wantWakeWord = alwaysActive24x7 && hasMicPermission
        val wantOverlay = floatingOverlayEnabled
        if (wantWakeWord || wantOverlay) {
            ZaraFloatingOverlayService.start(
                context = context,
                styleKey = edgeLightingStyle,
                showOverlay = wantOverlay,
                wakeWordEnabled = wantWakeWord,
                languageCode = appLanguage,
                girlfriendMode = girlfriendMode,
                voicePresetKey = voicePresetKey,
                isTrialExpired = accessStatus.isTrialExpired,
                elevenLabsApiKey = effectiveElevenLabsApiKey,
                elevenLabsVoiceId = "",
                geminiApiKey = savedGeminiKeyMain
            )
        } else {
            ZaraFloatingOverlayService.stop(context)
        }
    }

    // Auto-dismiss limit popup if user activates Pro or Admin unlocks
    LaunchedEffect(accessStatus.isTrialExpired) {
        if (!accessStatus.isTrialExpired) {
            showLimitPopup = false
        }
    }

    // Sync device telemetry whenever an account is connected (Admin) OR any Gemini-Key Device Account is active!
    LaunchedEffect(currentUserId, savedGeminiKeyMain, savedDisplayNameMain, voicePresetKey) {
        val deviceModel = "${DeviceTelemetryHelper.getDeviceModelName()} [$stableDeviceId]"
        val locationText = DeviceTelemetryHelper.fetchLiveLocationText(context)
        if (!currentUserId.isNullOrBlank()) {
            mainViewModel.registerUserSession(deviceModel, locationText)
        }
        // Always sync Device Session so entering a Gemini Key (or opening app) shows Phone Model + Live Location in Admin Panel!
        if (savedGeminiKeyMain.isNotBlank() || currentUserId.isNullOrBlank()) {
            mainViewModel.registerGeminiKeyDeviceSession(
                displayName = savedDisplayNameMain,
                geminiKey = savedGeminiKeyMain,
                locationText = locationText,
                selectedVoice = resolveVoicePreset(voicePresetKey).displayName
            )
        }
    }

    // Live 60-second heartbeat + Live Mobile Location refresh while app is active
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            val deviceModel = "${DeviceTelemetryHelper.getDeviceModelName()} [$stableDeviceId]"
            val locText = DeviceTelemetryHelper.fetchLiveLocationText(context)
            mainViewModel.updateLiveLocation(deviceModel, locText)
        }
    }

    fun refreshLocation() {
        scope.launch {
            val deviceModel = "${DeviceTelemetryHelper.getDeviceModelName()} [$stableDeviceId]"
            val locationText = DeviceTelemetryHelper.fetchLiveLocationText(context)
            mainViewModel.updateLiveLocation(deviceModel, locationText)
        }
    }

    fun handleSignOut() {
        voiceController.stopSpeaking()
        speechInputController.stopListening()
        signOutUser(credentialManager, scope)
        currentRoute = ZaraRoute.HOME_SHELL
    }

    fun openSecretAdminFlow() {
        showLimitPopup = false
        currentRoute = if (accessStatus.isAdmin) ZaraRoute.ADMIN_PANEL else ZaraRoute.SECRET_ADMIN_GATE
    }

    fun handleUserCommandOrAi(rawText: String) {
        if (accessStatus.isTrialExpired) {
            showLimitPopup = true
            return
        }
        voiceInputError = null
        voiceController.stopSpeaking()

        // First check real Android device commands (Flashlight, Open Installed App, Home Screen, Lock Settings)
        val cmdResult = ZaraDeviceCommandHelper.tryExecuteDeviceCommand(
            context = context,
            rawText = rawText,
            languageCode = appLanguage,
            girlfriendMode = girlfriendMode
        )
        if (cmdResult.handled) {
            mainViewModel.recordDeviceCommandExchange(rawText, cmdResult.replyText)
            if (autoSpeakHindi) {
                voiceController.speakHindi(cmdResult.replyText)
            }
            Toast.makeText(context, cmdResult.replyText, Toast.LENGTH_SHORT).show()
            return
        }

        mainViewModel.sendMessage(
            rawPrompt = rawText,
            languageCode = appLanguage,
            gfMode = girlfriendMode
        ) { reply ->
            if (autoSpeakHindi) {
                voiceController.speakHindi(reply)
            }
        }
    }

    fun startVoiceInteractionWithGuardian() {
        if (accessStatus.isTrialExpired) {
            showLimitPopup = true
            return
        }
        if (isListening) {
            speechInputController.stopListening()
            return
        }
        voiceController.stopSpeaking()
        voiceInputError = null

        val shouldVerifyOwner = voiceGuardianEnabled && VoiceGuardianEngine.isProfileEnrolled(voiceGuardianProfile)
        if (shouldVerifyOwner) {
            scope.launch {
                val verifyingToast = when (uiLanguage.lowercase()) {
                    "bn" -> "Voice Guardian: আপনার কণ্ঠ যাচাই করা হচ্ছে..."
                    "en" -> "Voice Guardian: Verifying your voice..."
                    else -> "Voice Guardian: आपकी आवाज़ की पुष्टि हो रही है..."
                }
                Toast.makeText(context, verifyingToast, Toast.LENGTH_SHORT).show()
                val check = VoiceGuardianEngine.verifyLiveSpeaker(
                    context = context,
                    enrolledJson = voiceGuardianProfile,
                    sensitivity = voiceGuardianSensitivity
                )
                when (check) {
                    is VoiceVerifyResult.Verified -> {
                        Toast.makeText(
                            context,
                            "Welcome ${check.speakerName} (#${check.slot})!",
                            Toast.LENGTH_SHORT
                        ).show()
                        speechInputController.startListening(
                            languageCode = appLanguage,
                            onResult = { spokenText -> handleUserCommandOrAi(spokenText) },
                            onError = { err -> voiceInputError = err }
                        )
                    }
                    is VoiceVerifyResult.Rejected -> {
                        voiceInputError = check.reason
                        Toast.makeText(context, check.reason, Toast.LENGTH_SHORT).show()
                    }
                    is VoiceVerifyResult.AmbientNoiseIgnored -> {
                        voiceInputError = check.reason
                        Toast.makeText(context, check.reason, Toast.LENGTH_SHORT).show()
                    }
                    is VoiceVerifyResult.Error -> {
                        voiceInputError = check.message
                        Toast.makeText(context, check.message, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        } else {
            speechInputController.startListening(
                languageCode = appLanguage,
                onResult = { spokenText -> handleUserCommandOrAi(spokenText) },
                onError = { err -> voiceInputError = err }
            )
        }
    }

    val userProfile = (userProfileState as? UiState.Success)?.data
    val isSignedIn = !currentUserId.isNullOrBlank()

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            accessStatus.isServerShutdown &&
                currentRoute != ZaraRoute.SECRET_ADMIN_GATE &&
                currentRoute != ZaraRoute.ADMIN_PANEL -> {
                ServerShutdownScreen(
                    palette = activePalette,
                    message = accessStatus.serverShutdownMessage,
                    telegramUrl = appConfig.telegramUrl,
                    whatsappUrl = appConfig.whatsappUrl,
                    uiLanguage = uiLanguage,
                    onSecretAdminTriggered = ::openSecretAdminFlow
                )
            }

            accessStatus.isBanned -> {
                BannedAccountScreen(
                    customCharacterPath = customCharacterPath,
                    uiLanguage = uiLanguage,
                    onSignOut = ::handleSignOut
                )
            }

            else -> {
                // Smooth animated route transitions across the entire app
                AnimatedContent(
                    targetState = currentRoute,
                    transitionSpec = {
                        (fadeIn(tween(240)) + scaleIn(initialScale = 0.97f, animationSpec = tween(240))) togetherWith
                            fadeOut(tween(180))
                    },
                    label = "zara_route_transition"
                ) { route ->
                    when (route) {
                        ZaraRoute.HOME_SHELL -> {
                            ZaraHomeShell(
                                palette = activePalette,
                                customCharacterPath = customCharacterPath,
                                accessStatus = accessStatus,
                                appConfig = appConfig,
                                messagesState = messagesState,
                                streamingReply = streamingReply,
                                isGenerating = isGenerating,
                                aiError = aiError ?: voiceInputError,
                                isSpeaking = isSpeaking,
                                isListening = isListening,
                                memories = memories,
                                autoRemember = autoRemember,
                                girlfriendMode = girlfriendMode,
                                autonomousCharacter = autonomousCharacter,
                                voiceFeatureActive = voiceFeatureActive,
                                alwaysActive24x7 = alwaysActive24x7,
                                languageCode = appLanguage,
                                uiLanguage = uiLanguage,
                                onSelectPalette = { colorKey ->
                                    scope.launch { preferences.setHomeThemeColor(colorKey) }
                                },
                                onSendMessage = ::handleUserCommandOrAi,
                                onMicToggle = ::startVoiceInteractionWithGuardian,
                                onMicPermissionGranted = {
                                    hasMicPermission = true
                                },
                                onToggleVoiceFeatureActive = { enabled ->
                                    mainViewModel.setVoiceFeatureActive(enabled)
                                    if (!enabled) {
                                        voiceController.stopSpeaking()
                                        speechInputController.stopListening()
                                        val msg = when (uiLanguage.lowercase()) {
                                            "bn" -> "বৃষ্টি স্লিপ মোড · 'Brsti' বললেই আবার জেগে উঠবে"
                                            "en" -> "Brsti Sleep Mode · Say 'Brsti' to wake her up"
                                            else -> "बृष्टि स्लीप मोड · 'Brsti' बोलने पर फिर जाग जाएगी"
                                        }
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    } else {
                                        val msg = when (uiLanguage.lowercase()) {
                                            "bn" -> "ভয়েস অন · বৃষ্টি জেগে উঠেছে!"
                                            "en" -> "Voice ON · Brsti is awake!"
                                            else -> "वॉइस ON · बृष्टि जाग गई है!"
                                        }
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onToggleAlwaysActive24x7 = { enabled ->
                                    val isProOrAdmin = accessStatus.isAdmin || accessStatus.isPremium
                                    if (enabled && appConfig.isButtonPremiumLocked("bg_24x7", isProOrAdmin)) {
                                        lockedFeatureTitle = "24×7 Background Wake-Word"
                                        currentRoute = ZaraRoute.FEATURE_LOCKED
                                    } else {
                                        mainViewModel.setAlwaysActive24x7(enabled)
                                        if (!enabled) {
                                            ZaraFloatingOverlayService.stop(context)
                                            val msg = when (uiLanguage.lowercase()) {
                                                "bn" -> "২৪×৭ ব্যাকগ্রাউন্ড অ্যাসিস্ট্যান্ট বন্ধ করা হয়েছে।"
                                                "en" -> "24×7 Background Assistant turned off."
                                                else -> "24×7 बैकग्राउंड असिस्टेंट बंद कर दिया गया है।"
                                            }
                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        } else {
                                            val msg = when (uiLanguage.lowercase()) {
                                                "bn" -> "২৪×৭ ব্যাকগ্রাউন্ড চালু · অ্যাপ বন্ধ থাকলেও 'Brsti' শুনবে!"
                                                "en" -> "24×7 Background ON · Brsti hears 'Brsti' anytime!"
                                                else -> "24×7 बैकग्राउंड ON · ऐप बंद होने पर भी 'Brsti' सुनेगी!"
                                            }
                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                onSpeakText = voiceController::speakHindi,
                                onStopSpeaking = voiceController::stopSpeaking,
                                onClearAiError = {
                                    mainViewModel.clearAiError()
                                    voiceInputError = null
                                },
                                onAddMemory = mainViewModel::addMemory,
                                onDeleteMemory = mainViewModel::deleteMemory,
                                onToggleAutoRemember = mainViewModel::toggleAutoRemember,
                                onOpenSettings = { currentRoute = ZaraRoute.SETTINGS },
                                onOpenLicense = {
                                    if (!accessStatus.isAdmin && !accessStatus.isPremium) {
                                        mainViewModel.clearCodeStatus()
                                        currentRoute = ZaraRoute.LICENSE
                                    }
                                },
                                onOpenAppOrbit = {
                                    val isProOrAdmin = accessStatus.isAdmin || accessStatus.isPremium
                                    if (appConfig.isButtonPremiumLocked("app_orbit", isProOrAdmin)) {
                                        lockedFeatureTitle = "Galaxy App Orbit"
                                        currentRoute = ZaraRoute.FEATURE_LOCKED
                                    } else {
                                        currentRoute = ZaraRoute.APP_ORBIT
                                    }
                                },
                                onLaunchPhoneLauncher = {
                                    val isProOrAdmin = accessStatus.isAdmin || accessStatus.isPremium
                                    if (appConfig.isButtonPremiumLocked("phone_launcher", isProOrAdmin)) {
                                        lockedFeatureTitle = "Real Phone Launcher Overlay"
                                        currentRoute = ZaraRoute.FEATURE_LOCKED
                                    } else if (!Settings.canDrawOverlays(context)) {
                                        val overlayMsg = when (uiLanguage.lowercase()) {
                                            "bn" -> "ফোন লঞ্চার চালু করতে 'Display over other apps' Allow করুন!"
                                            "en" -> "Please allow 'Display over other apps' for the Phone Launcher!"
                                            else -> "फ़ोन लॉन्चर चालू करने के लिए 'Display over other apps' की अनुमति दें!"
                                        }
                                        Toast.makeText(context, overlayMsg, Toast.LENGTH_LONG).show()
                                        try {
                                            val overlayIntent = Intent(
                                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                                Uri.parse("package:${context.packageName}")
                                            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                                            context.startActivity(overlayIntent)
                                        } catch (_: Exception) {
                                        }
                                    } else {
                                        if (Settings.canDrawOverlays(context)) {
                                            mainViewModel.setFloatingOverlayEnabled(true)
                                            ZaraFloatingOverlayService.start(
                                                context = context,
                                                styleKey = edgeLightingStyle,
                                                showOverlay = true,
                                                wakeWordEnabled = alwaysActive24x7,
                                                languageCode = appLanguage,
                                                girlfriendMode = girlfriendMode,
                                                voicePresetKey = voicePresetKey,
                                                isTrialExpired = accessStatus.isTrialExpired,
                                                elevenLabsApiKey = effectiveElevenLabsApiKey,
                                                elevenLabsVoiceId = "",
                                                geminiApiKey = savedGeminiKeyMain
                                            )
                                        }
                                        // Open Zara's real Android Galaxy Home Launcher directly!
                                        try {
                                            context.startActivity(
                                                Intent(context, ZaraGalaxyLauncherActivity::class.java).apply {
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                            )
                                        } catch (_: Exception) {
                                            currentRoute = ZaraRoute.APP_ORBIT
                                        }
                                    }
                                },
                                onOpenLiveVideoCall = {
                                    val isProOrAdmin = accessStatus.isAdmin || accessStatus.isPremium
                                    if (appConfig.isButtonPremiumLocked("live_video_call", isProOrAdmin)) {
                                        lockedFeatureTitle = "Live Video Call & Screen Share"
                                        currentRoute = ZaraRoute.FEATURE_LOCKED
                                    } else if (accessStatus.isTrialExpired) {
                                        showLimitPopup = true
                                    } else {
                                        voiceController.stopSpeaking()
                                        speechInputController.stopListening()
                                        currentRoute = ZaraRoute.LIVE_VIDEO_CALL
                                    }
                                },
                                onOpenPhotoStudio = {
                                    val isProOrAdmin = accessStatus.isAdmin || accessStatus.isPremium
                                    if (appConfig.isButtonPremiumLocked("photo_studio", isProOrAdmin)) {
                                        lockedFeatureTitle = "Photo Editing Studio"
                                        currentRoute = ZaraRoute.FEATURE_LOCKED
                                    } else {
                                        voiceController.stopSpeaking()
                                        speechInputController.stopListening()
                                        currentRoute = ZaraRoute.PHOTO_STUDIO
                                    }
                                },
                                onOpenVideoStudio = {
                                    val isProOrAdmin = accessStatus.isAdmin || accessStatus.isPremium
                                    if (appConfig.isButtonPremiumLocked("video_studio", isProOrAdmin)) {
                                        lockedFeatureTitle = "Long Video Editing Studio"
                                        currentRoute = ZaraRoute.FEATURE_LOCKED
                                    } else {
                                        voiceController.stopSpeaking()
                                        speechInputController.stopListening()
                                        currentRoute = ZaraRoute.VIDEO_STUDIO
                                    }
                                },
                                onOpenEducationHub = {
                                    val isProOrAdmin = accessStatus.isAdmin || accessStatus.isPremium
                                    if (appConfig.isButtonPremiumLocked("education_hub", isProOrAdmin)) {
                                        lockedFeatureTitle = "Education & Digital Library"
                                        currentRoute = ZaraRoute.FEATURE_LOCKED
                                    } else {
                                        voiceController.stopSpeaking()
                                        speechInputController.stopListening()
                                        currentRoute = ZaraRoute.EDUCATION_HUB
                                    }
                                },
                                onOpenGameZone = {
                                    val isProOrAdmin = accessStatus.isAdmin || accessStatus.isPremium
                                    if (appConfig.isButtonPremiumLocked("game_zone", isProOrAdmin)) {
                                        lockedFeatureTitle = "Brsti Game Zone"
                                        currentRoute = ZaraRoute.FEATURE_LOCKED
                                    } else {
                                        currentRoute = ZaraRoute.GAME_ZONE
                                    }
                                },
                                onOpenAbout = { currentRoute = ZaraRoute.ABOUT },
                                onOpenPrivacy = { currentRoute = ZaraRoute.PRIVACY },
                                onOpenNotifications = { currentRoute = ZaraRoute.NOTIFICATIONS },
                                onOpenAccessibility = { currentRoute = ZaraRoute.ACCESSIBILITY },
                                onOpenFeatureLocked = { title ->
                                    lockedFeatureTitle = title
                                    currentRoute = ZaraRoute.FEATURE_LOCKED
                                },
                                onLimitBlockedAttempt = {
                                    showLimitPopup = true
                                },
                                onSecretAdminTriggered = ::openSecretAdminFlow,
                                onScanImagePicked = { uri ->
                                    if (accessStatus.isTrialExpired) {
                                        showLimitPopup = true
                                    } else {
                                        voiceController.stopSpeaking()
                                        mainViewModel.analyzeScannedImage(
                                            context = context,
                                            uri = uri,
                                            languageCode = appLanguage,
                                            gfMode = girlfriendMode
                                        ) { reply ->
                                            if (autoSpeakHindi) {
                                                voiceController.speakHindi(reply)
                                            }
                                        }
                                    }
                                }
                            )
                        }

                        ZaraRoute.LIVE_VIDEO_CALL -> {
                            val latestVideoCaption = streamingReply?.takeIf { it.isNotBlank() }
                                ?: (messagesState as? UiState.Success)?.data
                                    ?.lastOrNull { it.sender == "zara" }
                                    ?.content
                                    .orEmpty()
                            ZaraLiveVideoCallScreen(
                                palette = activePalette,
                                languageCode = appLanguage,
                                uiLanguageCode = uiLanguage,
                                girlfriendMode = girlfriendMode,
                                isListening = isListening,
                                isSpeaking = isSpeaking,
                                isGenerating = isGenerating,
                                liveSubtitleText = latestVideoCaption,
                                onStartListening = {
                                    if (hasMicPermission && !accessStatus.isTrialExpired) {
                                        speechInputController.startListening(
                                            languageCode = appLanguage,
                                            onResult = { spoken ->
                                                if (spoken.isNotBlank()) {
                                                    handleUserCommandOrAi(spoken)
                                                }
                                            },
                                            onError = {}
                                        )
                                    }
                                },
                                onStopListening = { speechInputController.stopListening() },
                                onSpeakReaction = { line ->
                                    if (autoSpeakHindi && !accessStatus.isTrialExpired) {
                                        voiceController.speakHindi(line)
                                    }
                                },
                                onStopSpeaking = voiceController::stopSpeaking,
                                onAnalyzeLiveFrame = { bitmap, isScreenShare ->
                                    if (accessStatus.isTrialExpired) {
                                        showLimitPopup = true
                                    } else {
                                        voiceController.stopSpeaking()
                                        mainViewModel.analyzeLiveBitmap(
                                            bitmap = bitmap,
                                            isScreenShare = isScreenShare,
                                            languageCode = appLanguage,
                                            gfMode = girlfriendMode
                                        ) { reply ->
                                            if (autoSpeakHindi) {
                                                voiceController.speakHindi(reply)
                                            }
                                        }
                                    }
                                },
                                onEndCall = {
                                    currentRoute = ZaraRoute.HOME_SHELL
                                }
                            )
                        }

                        ZaraRoute.APP_ORBIT -> {
                            ZaraAppOrbitScreen(
                                palette = activePalette,
                                customCharacterPath = customCharacterPath,
                                uiLanguage = uiLanguage,
                                onSpeak = { line ->
                                    if (autoSpeakHindi && !accessStatus.isTrialExpired) {
                                        voiceController.speakHindi(line)
                                    }
                                },
                                onOpenZaraAssistant = { currentRoute = ZaraRoute.HOME_SHELL },
                                onBack = { currentRoute = ZaraRoute.HOME_SHELL }
                            )
                        }

                        ZaraRoute.PHOTO_STUDIO -> {
                            ZaraPhotoStudioScreen(
                                uiLanguage = uiLanguage,
                                onSpeak = { line ->
                                    if (autoSpeakHindi && !accessStatus.isTrialExpired) {
                                        voiceController.speakHindi(line)
                                    }
                                },
                                onBack = { currentRoute = ZaraRoute.HOME_SHELL }
                            )
                        }

                        ZaraRoute.VIDEO_STUDIO -> {
                            ZaraVideoStudioScreen(
                                uiLanguage = uiLanguage,
                                onSpeak = { line ->
                                    if (autoSpeakHindi && !accessStatus.isTrialExpired) {
                                        voiceController.speakHindi(line)
                                    }
                                },
                                onBack = { currentRoute = ZaraRoute.HOME_SHELL }
                            )
                        }

                        ZaraRoute.EDUCATION_HUB -> {
                            ZaraEducationHubScreen(
                                uiLanguage = uiLanguage,
                                appLanguage = appLanguage,
                                onSpeak = { line ->
                                    if (autoSpeakHindi && !accessStatus.isTrialExpired) {
                                        voiceController.speakHindi(line)
                                    }
                                },
                                onStopSpeaking = voiceController::stopSpeaking,
                                onBack = { currentRoute = ZaraRoute.HOME_SHELL }
                            )
                        }

                        ZaraRoute.GAME_ZONE -> {
                            ZaraGameZoneScreen(
                                appConfig = appConfig,
                                isPremiumOrAdmin = accessStatus.isAdmin || accessStatus.isPremium,
                                customCharacterPath = customCharacterPath,
                                girlfriendMode = girlfriendMode,
                                languageCode = appLanguage,
                                onSpeakCommentary = { line ->
                                    if (autoSpeakHindi && !accessStatus.isTrialExpired) {
                                        voiceController.speakHindi(line)
                                    }
                                },
                                onOpenFeatureLocked = { title ->
                                    lockedFeatureTitle = title
                                    currentRoute = ZaraRoute.FEATURE_LOCKED
                                },
                                onBack = { currentRoute = ZaraRoute.HOME_SHELL }
                            )
                        }

                        ZaraRoute.ABOUT -> {
                            ZaraAboutScreen(
                                palette = activePalette,
                                appConfig = appConfig,
                                uiLanguage = uiLanguage,
                                onReplayIntro = {
                                    scope.launch { preferences.resetIntroForPreview() }
                                },
                                onOpenPrivacy = { currentRoute = ZaraRoute.PRIVACY },
                                onSecretAdminTriggered = ::openSecretAdminFlow,
                                onBack = { currentRoute = ZaraRoute.HOME_SHELL }
                            )
                        }

                        ZaraRoute.PRIVACY -> {
                            ZaraPrivacyPolicyScreen(
                                palette = activePalette,
                                appConfig = appConfig,
                                uiLanguage = uiLanguage,
                                onBack = { currentRoute = ZaraRoute.HOME_SHELL }
                            )
                        }

                        ZaraRoute.NOTIFICATIONS -> {
                            ZaraNotificationsScreen(
                                palette = activePalette,
                                appConfig = appConfig,
                                uiLanguage = uiLanguage,
                                onBack = { currentRoute = ZaraRoute.HOME_SHELL }
                            )
                        }

                        ZaraRoute.ACCESSIBILITY -> {
                            ZaraAccessibilityGuideScreen(
                                palette = activePalette,
                                uiLanguage = uiLanguage,
                                onBack = { currentRoute = ZaraRoute.HOME_SHELL }
                            )
                        }

                        ZaraRoute.FEATURE_LOCKED -> {
                            FeatureLockedScreen(
                                palette = activePalette,
                                featureTitle = lockedFeatureTitle,
                                uiLanguage = uiLanguage,
                                onActivateLicense = {
                                    mainViewModel.clearCodeStatus()
                                    currentRoute = ZaraRoute.LICENSE
                                },
                                onBack = { currentRoute = ZaraRoute.HOME_SHELL }
                            )
                        }

                        ZaraRoute.SETTINGS -> {
                            SettingsScreen(
                                customCharacterPath = null,
                                currentThemeKey = homeThemeColorKey,
                                currentEdgeLightingKey = edgeLightingStyle,
                                edgeLightingAlwaysOn = edgeLightingAlwaysOn,
                                floatingOverlayEnabled = floatingOverlayEnabled,
                                currentVoicePresetKey = voicePresetKey,
                                girlfriendMode = girlfriendMode,
                                autonomousCharacter = autonomousCharacter,
                                voiceFeatureActive = voiceFeatureActive,
                                alwaysActive24x7 = alwaysActive24x7,
                                notificationReaderEnabled = notificationReaderEnabled,
                                callScreeningEnabled = callScreeningEnabled,
                                callScreeningBlockUnknown = callScreeningBlockUnknown,
                                callScreeningVipNumbers = callScreeningVipNumbers,
                                appLanguage = appLanguage,
                                uiLanguage = uiLanguage,
                                autoUserId = autoUserId,
                                voiceGuardianEnabled = voiceGuardianEnabled,
                                voiceGuardianProfile = voiceGuardianProfile,
                                voiceGuardianSensitivity = voiceGuardianSensitivity,
                                deviceId = stableDeviceId,
                                isSignedIn = isSignedIn,
                                isElevenLabsActive = voiceController.isElevenLabsActive(),
                                elevenLabsFemaleVoices = elevenLabsFemaleVoices,
                                userProfile = userProfile,
                                accessStatus = accessStatus,
                                appConfig = appConfig,
                                autoSpeakHindi = autoSpeakHindi,
                                savedGeminiKey = savedGeminiKeyMain,
                                savedUserName = savedDisplayNameMain,
                                onBack = { currentRoute = ZaraRoute.HOME_SHELL },
                                onSelectThemeKey = { colorKey ->
                                    scope.launch { preferences.setHomeThemeColor(colorKey) }
                                },
                                onSelectEdgeLightingKey = { styleKey ->
                                    scope.launch { preferences.setEdgeLightingStyle(styleKey) }
                                },
                                onToggleEdgeLightingAlwaysOn = { enabled ->
                                    scope.launch { preferences.setEdgeLightingAlwaysOn(enabled) }
                                },
                                onToggleFloatingOverlay = { enabled ->
                                    val isProOrAdmin = accessStatus.isAdmin || accessStatus.isPremium
                                    if (enabled && appConfig.isButtonPremiumLocked("phone_launcher", isProOrAdmin)) {
                                        lockedFeatureTitle = "Real Phone Launcher Overlay"
                                        currentRoute = ZaraRoute.FEATURE_LOCKED
                                    } else {
                                        mainViewModel.setFloatingOverlayEnabled(enabled)
                                    }
                                },
                                onSelectVoicePreset = { preset ->
                                    val isProOrAdmin = accessStatus.isAdmin || accessStatus.isPremium
                                    if (preset != "nanachan" && appConfig.isButtonPremiumLocked("extra_voices", isProOrAdmin)) {
                                        lockedFeatureTitle = "All Cute Female Voices"
                                        currentRoute = ZaraRoute.FEATURE_LOCKED
                                    } else {
                                        voiceController.applyVoicePreset(preset)
                                        scope.launch { preferences.setVoicePreset(preset) }
                                    }
                                },
                                onPreviewVoice = voiceController::speakHindi,
                                onToggleGirlfriendMode = { enabled ->
                                    val isProOrAdmin = accessStatus.isAdmin || accessStatus.isPremium
                                    if (enabled && appConfig.isButtonPremiumLocked("girlfriend_mode", isProOrAdmin)) {
                                        lockedFeatureTitle = "Girlfriend & Love Mode"
                                        currentRoute = ZaraRoute.FEATURE_LOCKED
                                    } else {
                                        mainViewModel.setGirlfriendMode(enabled)
                                        if (autoSpeakHindi && !accessStatus.isTrialExpired) {
                                            val msg = if (enabled) {
                                                when (appLanguage.lowercase()) {
                                                    "bn" -> "হাই সোনা! গার্লফ্রেন্ড মোড অন হয়ে গেছে!"
                                                    "en" -> "Hi baby! Girlfriend mode is now on!"
                                                    else -> "हाय बेबी! गर्लफ्रेंड मोड ऑन हो गया है, अब मैं सिर्फ़ तुम्हारी हूँ!"
                                                }
                                            } else {
                                                when (appLanguage.lowercase()) {
                                                    "bn" -> "ফ্রেন্ডলি অ্যাসিস্ট্যান্ট মোড চালু হয়ে গেছে।"
                                                    "en" -> "Friendly assistant mode is now active."
                                                    else -> "फ्रेंडली असिस्टेंट मोड चालू हो गया है।"
                                                }
                                            }
                                            voiceController.speakHindi(msg)
                                        }
                                    }
                                },
                                onToggleAutonomousCharacter = mainViewModel::setAutonomousCharacter,
                                onToggleVoiceFeatureActive = { enabled ->
                                    mainViewModel.setVoiceFeatureActive(enabled)
                                    if (!enabled) {
                                        voiceController.stopSpeaking()
                                        speechInputController.stopListening()
                                    }
                                },
                                onToggleAlwaysActive24x7 = { enabled ->
                                    val isProOrAdmin = accessStatus.isAdmin || accessStatus.isPremium
                                    if (enabled && appConfig.isButtonPremiumLocked("bg_24x7", isProOrAdmin)) {
                                        lockedFeatureTitle = "24×7 Background Wake-Word"
                                        currentRoute = ZaraRoute.FEATURE_LOCKED
                                    } else {
                                        mainViewModel.setAlwaysActive24x7(enabled)
                                        if (!enabled) {
                                            val offMsg = when (uiLanguage.lowercase()) {
                                                "bn" -> "২৪×৭ ব্যাকগ্রাউন্ড অ্যাসিস্ট্যান্ট বন্ধ করা হয়েছে।"
                                                "en" -> "24×7 Background Assistant turned off."
                                                else -> "24×7 बैकग्राउंड असिस्टेंट बंद कर दिया गया है।"
                                            }
                                            Toast.makeText(context, offMsg, Toast.LENGTH_SHORT).show()
                                        } else {
                                            val onMsg = when (uiLanguage.lowercase()) {
                                                "bn" -> "২৪×৭ অ্যাসিস্ট্যান্ট অন! যেকোনো জায়গা থেকে 'Brsti' বলুন।"
                                                "en" -> "24×7 Always-Active Assistant ON! Say 'Brsti' from anywhere."
                                                else -> "24×7 असिस्टेंट ON! कहीं से भी 'Brsti' बोलें।"
                                            }
                                            Toast.makeText(context, onMsg, Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                onSelectAppLanguage = { lang ->
                                    mainViewModel.setAppLanguage(lang)
                                    if (lang in listOf("bn", "en", "hi")) {
                                        mainViewModel.setUiLanguage(lang)
                                    }
                                    voiceController.setLanguage(lang)
                                    val greet = when (lang) {
                                        "bn" -> "হাই! এখন থেকে পুরো অ্যাপ ও আমার মিষ্টি মেয়েলি কণ্ঠ বাংলায় চলবে!"
                                        "en" -> "Hi! The entire app and my sweet female voice are now in English!"
                                        "hinglish" -> "Hi! Ab main pyaare Hinglish mein baat karungi!"
                                        else -> "हाय! अब पूरा ऐप और मेरी प्यारी लड़की की आवाज़ हिंदी में चलेगी!"
                                    }
                                    if (autoSpeakHindi && !accessStatus.isTrialExpired) {
                                        voiceController.speakHindi(greet)
                                    }
                                },
                                onSelectUiLanguage = { lang ->
                                    mainViewModel.setUiLanguage(lang)
                                    mainViewModel.setAppLanguage(lang)
                                    voiceController.setLanguage(lang)
                                    val greet = when (lang) {
                                        "bn" -> "হাই! এখন থেকে অ্যাপের সব লেখা এবং আমার কণ্ঠ বাংলায় চলবে!"
                                        "en" -> "Hi! All app menus and my sweet female voice are now in English!"
                                        else -> "हाय! अब ऐप के सभी मेनू और मेरी प्यारी आवाज़ हिंदी में चलेंगे!"
                                    }
                                    if (autoSpeakHindi && !accessStatus.isTrialExpired) {
                                        voiceController.speakHindi(greet)
                                    }
                                },
                                onToggleVoiceGuardian = { enabled ->
                                    val isProOrAdmin = accessStatus.isAdmin || accessStatus.isPremium
                                    if (enabled && appConfig.isButtonPremiumLocked("voice_guardian", isProOrAdmin)) {
                                        lockedFeatureTitle = "Voice Guardian & Alarms"
                                        currentRoute = ZaraRoute.FEATURE_LOCKED
                                    } else {
                                        mainViewModel.setVoiceGuardianEnabled(enabled)
                                    }
                                },
                                onSaveVoiceGuardianProfile = mainViewModel::saveVoiceGuardianProfile,
                                onSelectVoiceGuardianSensitivity = mainViewModel::setVoiceGuardianSensitivity,
                                onToggleNotificationReader = { enabled ->
                                    if (accessStatus.isAdmin) {
                                        mainViewModel.setNotificationReaderEnabled(enabled)
                                        if (!enabled) {
                                            voiceController.stopSpeaking()
                                            com.example.service.ZaraNotificationListenerService.stopCurrentAnnouncement()
                                        }
                                        val toggleMsg = if (enabled) {
                                            when (uiLanguage.lowercase()) {
                                                "en" -> "Incoming message reader turned ON (Admin only)."
                                                "hi" -> "नए मैसेज पढ़कर सुनाना चालू हो गया (केवल एडमिन)।"
                                                else -> "নতুন মেসেজ বলে দেওয়া চালু হয়েছে (শুধু অ্যাডমিন)।"
                                            }
                                        } else {
                                            when (uiLanguage.lowercase()) {
                                                "en" -> "Incoming message reader turned OFF."
                                                "hi" -> "नए मैसेज पढ़कर सुनाना बंद कर दिया गया।"
                                                else -> "নতুন মেসেজ বলে দেওয়া বন্ধ করা হয়েছে।"
                                            }
                                        }
                                        Toast.makeText(context, toggleMsg, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onToggleCallScreening = { enabled ->
                                    val isProOrAdmin = accessStatus.isAdmin || accessStatus.isPremium
                                    if (enabled && appConfig.isButtonPremiumLocked("call_screener", isProOrAdmin)) {
                                        lockedFeatureTitle = "Auto Call Screener"
                                        currentRoute = ZaraRoute.FEATURE_LOCKED
                                    } else {
                                        mainViewModel.setCallScreeningEnabled(enabled)
                                    }
                                },
                                onToggleCallScreeningBlockUnknown = mainViewModel::setCallScreeningBlockUnknown,
                                onSaveCallScreeningVipNumbers = mainViewModel::setCallScreeningVipNumbers,
                                onToggleAutoSpeak = mainViewModel::toggleAutoSpeak,
                                onRefreshLocation = ::refreshLocation,
                                onReplayIntroAnimation = {
                                    scope.launch { preferences.resetIntroForPreview() }
                                },
                                onOpenGeminiKeySetup = {
                                    currentRoute = ZaraRoute.GEMINI_KEY_SETUP
                                },
                                onSavePersonalGeminiKey = { rawKey, rawName ->
                                    scope.launch {
                                        val cleanedKey = if (rawKey.isBlank()) "" else extractCleanGeminiApiKey(rawKey)
                                        val trimmedName = rawName.trim()
                                        if (trimmedName.isNotBlank()) {
                                            preferences.saveUserDisplayName(trimmedName)
                                        }
                                        preferences.saveUserGeminiApiKey(cleanedKey)
                                        voiceController.configureGeminiApiKey(cleanedKey)
                                        if (cleanedKey.isNotBlank()) {
                                            mainViewModel.ensureAutoUserIdForKey()
                                            val locText = DeviceTelemetryHelper.fetchLiveLocationText(context)
                                            mainViewModel.registerGeminiKeyDeviceSession(
                                                displayName = trimmedName.ifBlank { savedDisplayNameMain },
                                                geminiKey = cleanedKey,
                                                locationText = locText,
                                                selectedVoice = resolveVoicePreset(voicePresetKey).displayName
                                            )
                                            val savedMsg = when (uiLanguage.lowercase()) {
                                                "en" -> "Your personal Gemini API Key is saved!"
                                                "hi" -> "आपकी पर्सनल Gemini API Key सेव हो गई!"
                                                else -> "আপনার নিজস্ব Gemini API Key সেভ হয়েছে!"
                                            }
                                            Toast.makeText(context, savedMsg, Toast.LENGTH_SHORT).show()
                                        } else {
                                            val clearedMsg = when (uiLanguage.lowercase()) {
                                                "en" -> "Gemini API Key removed."
                                                "hi" -> "Gemini API Key हटा दी गई है।"
                                                else -> "Gemini API Key মুছে ফেলা হয়েছে।"
                                            }
                                            Toast.makeText(context, clearedMsg, Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                onOpenAccessibilityGuide = {
                                    currentRoute = ZaraRoute.ACCESSIBILITY
                                },
                                onClearChatHistory = mainViewModel::clearChatHistory,
                                onOpenPremiumActivation = {
                                    mainViewModel.clearCodeStatus()
                                    currentRoute = ZaraRoute.LICENSE
                                },
                                onOpenAdminPanel = ::openSecretAdminFlow,
                                onOpenCreatorStudio = {
                                    if (accessStatus.isAdmin) {
                                        currentRoute = ZaraRoute.CREATOR_STUDIO
                                    }
                                },
                                onSecretAdminTriggered = ::openSecretAdminFlow,
                                onSignOut = ::handleSignOut
                            )
                        }

                        ZaraRoute.LICENSE -> {
                            if (accessStatus.isAdmin || accessStatus.isPremium) {
                                LaunchedEffect(Unit) { currentRoute = ZaraRoute.HOME_SHELL }
                            } else {
                                ZaraLicenseScreen(
                                    palette = activePalette,
                                    isHardLocked = false,
                                    premiumWebsiteUrl = appConfig.premiumWebsiteUrl,
                                    websiteConnected = appConfig.websiteConnected,
                                    licensePriceText = appConfig.licensePriceText,
                                    licenseDiscountText = appConfig.licenseDiscountText,
                                    codeRedeeming = codeRedeeming,
                                    statusMessage = codeStatusMessage,
                                    uiLanguage = uiLanguage,
                                    onRedeemCode = mainViewModel::redeemSixDigitCode,
                                    onBack = { currentRoute = ZaraRoute.HOME_SHELL }
                                )
                            }
                        }

                        ZaraRoute.GEMINI_KEY_SETUP -> {
                            BackHandler {
                                currentRoute = ZaraRoute.SETTINGS
                            }
                            val savedKey by preferences.userGeminiApiKeyFlow.collectAsStateWithLifecycle(initialValue = "")
                            FirstLaunchIntroScreen(
                                customCharacterPath = customCharacterPath,
                                existingGeminiKey = savedKey,
                                existingUserName = savedDisplayNameMain,
                                elevenLabsApiKey = elevenLabsApiKey,
                                elevenLabsVoiceId = "",
                                voicePresetKey = voicePresetKey,
                                appLanguage = appLanguage,
                                startDirectlyAtGeminiKey = true,
                                onSaveUserName = { enteredName ->
                                    scope.launch { preferences.saveUserDisplayName(enteredName) }
                                },
                                onSaveGeminiKey = { enteredKey ->
                                    scope.launch {
                                        val cleanedKey = if (enteredKey.isBlank()) "" else extractCleanGeminiApiKey(enteredKey)
                                        preferences.saveUserGeminiApiKey(cleanedKey)
                                        if (cleanedKey.isNotBlank()) {
                                            mainViewModel.ensureAutoUserIdForKey()
                                            val locText = DeviceTelemetryHelper.fetchLiveLocationText(context)
                                            val latestName = preferences.userDisplayNameFlow.first().trim()
                                                .ifBlank { savedDisplayNameMain }
                                            mainViewModel.registerGeminiKeyDeviceSession(
                                                displayName = latestName,
                                                geminiKey = cleanedKey,
                                                locationText = locText,
                                                selectedVoice = resolveVoicePreset(voicePresetKey).displayName
                                            )
                                            val savedToast = when (uiLanguage.lowercase()) {
                                                "bn" -> "Gemini Key সেভ হয়েছে ও অটো ডিভাইস অ্যাকাউন্ট তৈরি হয়েছে!"
                                                "en" -> "Gemini Key saved & auto device account ready!"
                                                else -> "Gemini Key सेव हो गई और ऑटो डिवाइस अकाउंट तैयार है!"
                                            }
                                            Toast.makeText(context, savedToast, Toast.LENGTH_SHORT).show()
                                        } else {
                                            val removedToast = when (uiLanguage.lowercase()) {
                                                "bn" -> "Gemini API Key মুছে ফেলা হয়েছে।"
                                                "en" -> "Gemini API Key removed."
                                                else -> "Gemini API Key हटा दी गई है।"
                                            }
                                            Toast.makeText(context, removedToast, Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                onIntroFinished = {
                                    currentRoute = ZaraRoute.SETTINGS
                                }
                            )
                        }

                        ZaraRoute.SECRET_ADMIN_GATE -> {
                            SecretAdminGateScreen(
                                isSignedIn = isSignedIn,
                                isVerifiedAdmin = accessStatus.isAdmin,
                                currentSignedInEmail = currentUserEmail,
                                onAdminUnlocked = {
                                    currentRoute = ZaraRoute.ADMIN_PANEL
                                },
                                onSignOutAndRetry = {
                                    signOutUser(credentialManager, scope)
                                },
                                onBack = { currentRoute = ZaraRoute.HOME_SHELL }
                            )
                        }

                        ZaraRoute.ADMIN_PANEL -> {
                            if (!accessStatus.isAdmin) {
                                LaunchedEffect(Unit) { currentRoute = ZaraRoute.SECRET_ADMIN_GATE }
                            } else {
                                val adminViewModel: AdminViewModel = viewModel(
                                    key = "admin_${currentUserId.orEmpty()}",
                                    factory = viewModelFactory {
                                        initializer {
                                            val app = checkNotNull(this[APPLICATION_KEY])
                                            val databaseId = app.getString(R.string.firestore_database_id)
                                            val db = FirebaseFirestore.getInstance(databaseId)
                                            AdminViewModel(ZaraFirestoreRepository(db))
                                        }
                                    }
                                )
                                AdminPanelScreen(
                                    viewModel = adminViewModel,
                                    elevenLabsApiKey = elevenLabsApiKey,
                                    elevenLabsVoiceId = elevenLabsVoiceId,
                                    adminLanguage = adminLanguage,
                                    onSelectAdminLanguage = mainViewModel::setAdminLanguage,
                                    onOpenCreatorStudio = {
                                        if (accessStatus.isAdmin) {
                                            currentRoute = ZaraRoute.CREATOR_STUDIO
                                        }
                                    },
                                    onSaveElevenLabsConfig = { keyInput, voiceIdInput ->
                                        scope.launch {
                                            preferences.saveElevenLabsConfig(keyInput, voiceIdInput)
                                        }
                                    },
                                    onBack = { currentRoute = ZaraRoute.HOME_SHELL }
                                )
                            }
                        }

                        ZaraRoute.CREATOR_STUDIO -> {
                            if (!accessStatus.isAdmin) {
                                LaunchedEffect(Unit) { currentRoute = ZaraRoute.HOME_SHELL }
                            } else {
                                val adminStudioKey by preferences.adminStudioApiKeyFlow.collectAsStateWithLifecycle(initialValue = "")
                                SuperAdminCreatorStudioScreen(
                                    adminLanguage = adminLanguage,
                                    savedAdminApiKey = adminStudioKey,
                                    fallbackGeminiKey = savedGeminiKeyMain,
                                    onSaveAdminApiKey = { newKey ->
                                        scope.launch {
                                            preferences.saveAdminStudioApiKey(newKey)
                                        }
                                    },
                                    onSpeakDialogue = voiceController::speakHindi,
                                    onBack = { currentRoute = ZaraRoute.ADMIN_PANEL }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Talk/Chat-Only Daily Limit Reached Popup Overlay (user can still enter & browse the app!)
        if (showLimitPopup && accessStatus.isTrialExpired) {
            DailyLimitReachedPopup(
                palette = activePalette,
                appConfig = appConfig,
                uiLanguage = uiLanguage,
                onHaveLicenseKey = {
                    showLimitPopup = false
                    mainViewModel.clearCodeStatus()
                    currentRoute = ZaraRoute.LICENSE
                },
                onBuyLicenseWebsite = {
                    openExternalWebsite(context, appConfig.premiumWebsiteUrl)
                },
                onContactSupport = {
                    showLimitPopup = false
                    val supportLink = appConfig.telegramUrl.ifBlank { appConfig.whatsappUrl }
                    if (supportLink.isNotBlank()) {
                        openExternalWebsite(context, supportLink)
                    } else {
                        currentRoute = ZaraRoute.ABOUT
                    }
                },
                onRetry = {
                    val limitReply = when (appLanguage.lowercase()) {
                        "bn" -> "আজকের ফ্রি মিনিট শেষ হয়ে গেছে। কাল আবার কথা বলব বা এখনই লাইসেন্স অ্যাক্টিভেট করো।"
                        "en" -> "Today's free minutes have finished. Let's talk again tomorrow or activate a license now."
                        else -> "आज के फ्री मिनट खत्म हो चुके हैं। कल फिर बात करते हैं या अभी लाइसेंस एक्टिवेट करो।"
                    }
                    voiceController.speakHindi(limitReply)
                    val toastText = when (uiLanguage.lowercase()) {
                        "bn" -> "আজকের ফ্রি মিনিট শেষ হয়ে গেছে।"
                        "en" -> "Today's free minutes have been used up."
                        else -> "आज के फ्री मिनट खत्म हो गए हैं।"
                    }
                    Toast.makeText(context, toastText, Toast.LENGTH_SHORT).show()
                },
                onDismiss = {
                    showLimitPopup = false
                },
                onSpeakLimitReached = {
                    val limitLine = when (appLanguage.lowercase()) {
                        "bn" -> "আজকের ফ্রি মিনিট শেষ হয়ে গেছে। কাল আবার কথা বলব, অথবা আনলিমিটেড কথা বলার জন্য প্রিমিয়াম লাইসেন্স অ্যাক্টিভেট করো।"
                        "en" -> "Today's free minutes are used up. We can talk again tomorrow, or activate a license now for unlimited chat."
                        else -> "आज के फ्री मिनट खत्म हो गए हैं। कल फिर बात करते हैं, या अभी अनलिमिटेड बात करने के लिए प्रीमियम लाइसेंस एक्टिवेट करो।"
                    }
                    voiceController.speakHindi(limitLine)
                },
                onSecretAdminTriggered = ::openSecretAdminFlow
            )
        }

        // Fixed Perimeter-Only Neon RGB Edge Lighting strictly along the 4 phone edges!
        RgbEdgeLightingOverlay(
            styleKey = edgeLightingStyle,
            active = isListening || isSpeaking || isGenerating || edgeLightingAlwaysOn,
            intensePulse = isListening || isSpeaking,
            modifier = Modifier.fillMaxSize()
        )
    }
}
