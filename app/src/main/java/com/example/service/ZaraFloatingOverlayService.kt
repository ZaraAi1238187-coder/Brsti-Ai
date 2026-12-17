package com.example.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.BatteryManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.SweepGradient
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.HindiVoiceController
import com.example.data.ZaraAiEngine
import com.example.data.ZaraDeviceCommandHelper
import com.example.data.ZaraLiveVoiceSync
import com.example.data.ZaraOfflineBrain
import com.example.data.ZaraPreferences
import com.example.data.resolveVoicePreset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs

/**
 * 24/7 Hands-Free Zara Background Assistant + Floating 3D Orb & Stationary Perimeter RGB Border:
 *
 * 1. Always-On Wake Word ("Zara" / "জারা" / "ज़ारा"):
 *    Runs continuously in the background after onboarding until the user switches OFF
 *    "24×7 Background Assistant" in Settings or turns Voice OFF (Sleep mode).
 *    Saying "Zara ..." from ANY screen executes full phone controls (Flashlight, Open Any App,
 *    Scroll Down/Up, Lock Phone, Back, Home, Volume) OR speaks live Gemini AI replies aloud!
 *
 * 2. Optional Floating Perimeter RGB Border + Draggable 3D Zara Portrait Orb:
 *    When overlay permission is granted & enabled, renders a stationary perimeter-only RGB
 *    border and a draggable 3D Zara bubble over the home screen and other apps.
 */
class ZaraFloatingOverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var edgeBorderView: PerimeterRgbBorderView? = null
    private var orbView: FloatingGalaxyOrbitView? = null
    private var orbParams: WindowManager.LayoutParams? = null

    private var currentStyleKey: String = "rainbow"
    private var showOverlay: Boolean = false
    private var wakeWordEnabled: Boolean = true
    private var languageCode: String = "bn"
    private var girlfriendMode: Boolean = false
    private var voicePresetKey: String = "nanachan"
    private var isTrialExpired: Boolean = false
    private var geminiApiKey: String = ""

    private val mainHandler = Handler(Looper.getMainLooper())
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val aiEngine by lazy { ZaraAiEngine() }
    private var voiceController: HindiVoiceController? = null
    private var preferences: ZaraPreferences? = null

    private var speechRecognizer: SpeechRecognizer? = null
    private var isRecognizerListening: Boolean = false
    private var awaitingFollowUpCommand: Boolean = false
    private var followUpExpiresAtMs: Long = 0L
    private var isProcessingCommand: Boolean = false

    private val restartListenRunnable = Runnable {
        startWakeWordListenCycle()
    }

    private var lastBatteryAlertLevel: Int = -1
    private var lastBatteryAnnounceMs: Long = 0L

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            val now = System.currentTimeMillis()
            if (now - lastBatteryAnnounceMs < 45_000L && action == Intent.ACTION_BATTERY_CHANGED) return

            val msg = when (action) {
                Intent.ACTION_POWER_CONNECTED -> {
                    lastBatteryAnnounceMs = now
                    when (languageCode) {
                        "bn" -> "চার্জার কানেক্ট হয়েছে, ফোন এখন চার্জ হচ্ছে।"
                        "en" -> "Charger connected. Your phone is now charging."
                        else -> "चार्जर कनेक्ट हो गया है, फ़ोन चार्ज हो रहा है।"
                    }
                }
                Intent.ACTION_POWER_DISCONNECTED -> {
                    lastBatteryAnnounceMs = now
                    when (languageCode) {
                        "bn" -> "চার্জার খুলে নেওয়া হয়েছে।"
                        "en" -> "Charger disconnected."
                        else -> "चार्जर हटा दिया गया है।"
                    }
                }
                Intent.ACTION_BATTERY_CHANGED -> {
                    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                    val pct = (level * 100) / scale
                    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                    val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                        status == BatteryManager.BATTERY_STATUS_FULL
                    when {
                        pct == 100 && isCharging && lastBatteryAlertLevel != 100 -> {
                            lastBatteryAlertLevel = 100
                            lastBatteryAnnounceMs = now
                            when (languageCode) {
                                "bn" -> "তোমার ফোনের ব্যাটারি ১০০ শতাংশ ফুল চার্জ হয়ে গেছে, এখন চার্জার খুলে রাখতে পারো।"
                                "en" -> "Your battery is fully charged at 100 percent."
                                else -> "तुम्हारे फ़ोन की बैटरी 100 प्रतिशत फुल चार्ज हो गई है।"
                            }
                        }
                        pct in 1..15 && !isCharging && lastBatteryAlertLevel != 15 -> {
                            lastBatteryAlertLevel = 15
                            lastBatteryAnnounceMs = now
                            when (languageCode) {
                                "bn" -> "সতর্কতা! ব্যাটারি মাত্র $pct শতাংশ বাকি আছে, দয়া করে চার্জে দাও।"
                                "en" -> "Low battery alert! Only $pct percent left. Please plug in your charger."
                                else -> "बैटरी बहुत कम है, सिर्फ $pct प्रतिशत बची है। कृपया चार्जर लगा लो।"
                            }
                        }
                        pct in 25..95 -> {
                            lastBatteryAlertLevel = -1
                            null
                        }
                        else -> null
                    }
                }
                else -> null
            }

            if (!msg.isNullOrBlank() && !isTrialExpired) {
                voiceController?.speakHindi(msg)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as? WindowManager
        preferences = ZaraPreferences(applicationContext)
        voiceController = HindiVoiceController(applicationContext)
        isRunning = true
        try {
            val batteryFilter = IntentFilter().apply {
                addAction(Intent.ACTION_BATTERY_CHANGED)
                addAction(Intent.ACTION_POWER_CONNECTED)
                addAction(Intent.ACTION_POWER_DISCONNECTED)
            }
            registerReceiver(batteryReceiver, batteryFilter)
        } catch (_: Exception) {
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            wakeWordEnabled = false
            showOverlay = false
            serviceScope.launch {
                runCatching { preferences?.setAlwaysActive24x7(false) }
                runCatching { preferences?.setFloatingOverlayEnabled(false) }
            }
            stopSelf()
            return START_NOT_STICKY
        }

        if (intent != null) {
            currentStyleKey = intent.getStringExtra(EXTRA_STYLE_KEY) ?: currentStyleKey
            showOverlay = intent.getBooleanExtra(EXTRA_SHOW_OVERLAY, showOverlay)
            wakeWordEnabled = intent.getBooleanExtra(EXTRA_WAKE_WORD_ENABLED, wakeWordEnabled)
            languageCode = intent.getStringExtra(EXTRA_LANGUAGE_CODE) ?: languageCode
            girlfriendMode = intent.getBooleanExtra(EXTRA_GIRLFRIEND_MODE, girlfriendMode)
            voicePresetKey = intent.getStringExtra(EXTRA_VOICE_PRESET_KEY) ?: voicePresetKey
            isTrialExpired = intent.getBooleanExtra(EXTRA_IS_TRIAL_EXPIRED, isTrialExpired)
            val elevenKey = intent.getStringExtra(EXTRA_ELEVEN_LABS_KEY)
            val gemKey = intent.getStringExtra(EXTRA_GEMINI_API_KEY)
            if (elevenKey != null) {
                voiceController?.configureElevenLabs(elevenKey, "")
            }
            if (gemKey != null) {
                geminiApiKey = gemKey
                voiceController?.configureGeminiApiKey(geminiApiKey)
            }
        } else {
            // System restarted START_STICKY service after background reclaim: restore saved preferences
            serviceScope.launch {
                val prefs = preferences ?: return@launch
                val savedAlways = runCatching { prefs.alwaysActive24x7Flow.first() }.getOrDefault(true)
                val savedOverlay = runCatching { prefs.floatingOverlayEnabledFlow.first() }.getOrDefault(false)
                val savedLang = runCatching { prefs.appLanguageFlow.first() }.getOrDefault("bn")
                val savedGf = runCatching { prefs.girlfriendModeFlow.first() }.getOrDefault(false)
                val savedPreset = runCatching { prefs.voicePresetFlow.first() }.getOrDefault("nanachan")
                val savedStyle = runCatching { prefs.edgeLightingStyleFlow.first() }.getOrDefault("rainbow")
                val savedElevenKey = runCatching { prefs.elevenLabsApiKeyFlow.first() }.getOrDefault("")
                val savedGeminiKey = runCatching { prefs.userGeminiApiKeyFlow.first() }.getOrDefault("")
                mainHandler.post {
                    wakeWordEnabled = savedAlways
                    showOverlay = savedOverlay
                    languageCode = savedLang
                    girlfriendMode = savedGf
                    voicePresetKey = savedPreset
                    currentStyleKey = savedStyle
                    geminiApiKey = savedGeminiKey
                    voiceController?.configureGeminiApiKey(geminiApiKey)
                    voiceController?.configureElevenLabs(savedElevenKey, "")
                    voiceController?.applyVoicePreset(voicePresetKey)
                    voiceController?.setLanguage(languageCode)
                    voiceController?.setGirlfriendMode(girlfriendMode)
                    if (!savedAlways && !savedOverlay) {
                        stopSelf()
                    } else if (savedAlways) {
                        scheduleWakeWordListen(450L)
                    }
                }
            }
        }

        val hasAudioPerm = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val hasOverlayPerm = Settings.canDrawOverlays(this)

        // If neither overlay nor 24x7 wake-word can run, stop cleanly
        if ((!showOverlay || !hasOverlayPerm) && (!wakeWordEnabled || !hasAudioPerm)) {
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = buildForegroundNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val fgsType = if (wakeWordEnabled && hasAudioPerm) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            } else {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            }
            try {
                startForeground(NOTIFICATION_ID, notification, fgsType)
            } catch (_: Exception) {
                try {
                    startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
                } catch (_: Exception) {
                    stopSelf()
                    return START_NOT_STICKY
                }
            }
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        // Sync voice preset, language & romantic tone to background Neural TTS controller
        voiceController?.applyVoicePreset(voicePresetKey)
        voiceController?.setLanguage(languageCode)
        voiceController?.setGirlfriendMode(girlfriendMode)

        // Attach or detach floating overlay views
        if (showOverlay && hasOverlayPerm) {
            attachOrUpdateOverlayViews()
        } else {
            removeOverlayViews()
        }

        // Start or stop 24/7 wake-word recognition loop
        if (wakeWordEnabled && hasAudioPerm) {
            scheduleWakeWordListen(450L)
        } else {
            stopWakeWordRecognizer()
        }

        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Keep the 24x7 assistant alive seamlessly even if the user swipes the app away from Recents!
        // It only stops when explicitly turned OFF inside the app (or via Stop).
        val hasAudioPerm = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (wakeWordEnabled && hasAudioPerm) {
            foregroundAppVisible = false
            scheduleWakeWordListen(700L)
        }
        super.onTaskRemoved(rootIntent)
    }

    private fun buildForegroundNotification(): Notification {
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Brsti Ai 24×7 Assistant",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps Brsti Ai ready 24/7 to respond when you say 'Brsti' and control your phone hands-free."
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }

        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, ZaraFloatingOverlayService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val isOnline = ZaraOfflineBrain.isInternetAvailable(this)
        val hasAudioPerm = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val micActive = wakeWordEnabled && hasAudioPerm

        val netLabel = if (isOnline) "Online" else "Offline"
        val micLabel = if (micActive) "Mic ON" else "Muted"
        val titleText = if (foregroundCharacterSleeping || !micActive) {
            when (languageCode) {
                "bn" -> "বৃষ্টি এখন বিশ্রামে আছে"
                "en" -> "Brsti is resting"
                else -> "बृष्टि अभी आराम कर रही है"
            }
        } else {
            when (languageCode) {
                "bn" -> "বৃষ্টি এআই · $micLabel • $netLabel"
                "en" -> "Brsti Ai · $micLabel • $netLabel"
                else -> "बृष्टि एआई · $micLabel • $netLabel"
            }
        }

        val contentLine = if (!micActive) {
            "Mic Muted • $netLabel • চালু করতে নিচে ট্যাপ করুন"
        } else {
            when (languageCode) {
                "bn" -> "বৃষ্টি এখন বিশ্রামে আছে। Hey Brsti বললে জাগবে। ($netLabel)"
                "en" -> "Brsti is standing by. Say 'Hey Brsti' anytime to wake her. ($netLabel)"
                else -> "बृष्टि तैयार है। 'Hey Brsti' बोलते ही जाग जाएगी। ($netLabel)"
            }
        }

        val actionLabel = when (languageCode) {
            "bn" -> "চালু করো"
            "en" -> "Wake Brsti"
            else -> "चालू करो"
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(titleText)
            .setContentText(contentLine)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentLine))
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openPending)
            .addAction(0, actionLabel, openPending)
            .addAction(0, "Stop", stopPending)
            .build()
    }

    // --- 24/7 Wake Word Listening Loop ---

    private fun scheduleWakeWordListen(delayMs: Long) {
        mainHandler.removeCallbacks(restartListenRunnable)
        if (!wakeWordEnabled || !isRunning) return
        mainHandler.postDelayed(restartListenRunnable, delayMs)
    }

    private fun startWakeWordListenCycle() {
        if (!wakeWordEnabled || !isRunning) return
        val hasAudioPerm = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasAudioPerm) return

        // Yield whenever manual in-app mic or TTS is active so foreground speech stays crystal clear!
        // When Zara is sleeping on screen OR app is in background, keep listening for "Zara" wake-word!
        val ttsBusy = voiceController?.isSpeaking?.value == true
        val yieldForActiveForeground = foregroundAppVisible && !foregroundCharacterSleeping
        if (yieldForActiveForeground || foregroundMicBusy || ttsBusy || isProcessingCommand) {
            if (isRecognizerListening) {
                resetRecognizer()
            }
            scheduleWakeWordListen(1500L)
            return
        }

        if (isRecognizerListening) return
        if (!SpeechRecognizer.isRecognitionAvailable(this)) return

        try {
            if (speechRecognizer == null) {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
                    setRecognitionListener(wakeWordListener)
                }
            }
            val localeTag = when (languageCode) {
                "bn" -> "bn-IN"
                "en" -> "en-IN"
                else -> "hi-IN"
            }
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                if (!ZaraOfflineBrain.isInternetAvailable(this@ZaraFloatingOverlayService)) {
                    putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                }
            }
            isRecognizerListening = true
            speechRecognizer?.startListening(intent)
        } catch (_: Exception) {
            isRecognizerListening = false
            resetRecognizer()
            scheduleWakeWordListen(2500L)
        }
    }

    private fun stopWakeWordRecognizer() {
        mainHandler.removeCallbacks(restartListenRunnable)
        isRecognizerListening = false
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
    }

    private fun resetRecognizer() {
        isRecognizerListening = false
        try {
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
    }

    private val wakeWordListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {
            isRecognizerListening = false
        }

        override fun onError(error: Int) {
            isRecognizerListening = false
            val backoff = when (error) {
                SpeechRecognizer.ERROR_AUDIO,
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY,
                SpeechRecognizer.ERROR_CLIENT -> {
                    resetRecognizer()
                    2200L
                }
                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> {
                    // Stay connected in offline mode: reset & keep retrying with on-device offline speech pack!
                    resetRecognizer()
                    1800L
                }
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                    wakeWordEnabled = false
                    return
                }
                else -> 1100L
            }
            scheduleWakeWordListen(backoff)
        }

        override fun onResults(results: Bundle?) {
            isRecognizerListening = false
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty()
            val spoken = matches.firstOrNull()?.trim().orEmpty()
            if (spoken.isNotBlank()) {
                handleBackgroundUtterance(spoken)
            } else {
                scheduleWakeWordListen(800L)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {}
        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    private fun handleBackgroundUtterance(rawSpoken: String) {
        val lower = rawSpoken.lowercase(Locale.ROOT)
        val wakeTokens = listOf(
            "hey brsti", "hello brsti", "hey brishti", "hello brishti",
            "হ্যালো বৃষ্টি", "বৃষ্টি শুনছো", "হাই বৃষ্টি",
            "brsti", "brishti", "bristi", "bristy", "बृष्टि", "ब्रिस्टी", "বৃষ্টি"
        )
        val containsWakeWord = wakeTokens.any { it in lower }
        val inFollowUpWindow = awaitingFollowUpCommand && System.currentTimeMillis() < followUpExpiresAtMs

        if (!containsWakeWord && !inFollowUpWindow) {
            scheduleWakeWordListen(700L)
            return
        }

        // Wake Zara immediately from Sleep Standby!
        ZaraLiveVoiceSync.notifyWakeWordCalled()

        if (isTrialExpired) {
            awaitingFollowUpCommand = false
            val limitMsg = when (languageCode) {
                "bn" -> "আজকের ফ্রি লিমিট শেষ হয়ে গেছে। আনলিমিটেড ব্যবহারের জন্য বৃষ্টি প্রো অ্যাক্টিভেট করো।"
                "en" -> "Today's free limit is over. Activate Brsti Pro for unlimited 24/7 voice access."
                else -> "आज के फ्री मिनट खत्म हो गए हैं। अनलिमिटेड बात के लिए बृष्टि प्रो एक्टिवेट करो।"
            }
            voiceController?.speakHindi(limitMsg)
            scheduleWakeWordListen(4500L)
            return
        }

        // Remove the wake word itself to extract the actual command/question
        var commandBody = rawSpoken
        wakeTokens.forEach { token ->
            commandBody = commandBody.replace(Regex("(?i)\\b${Regex.escape(token)}\\b"), "").trim()
            commandBody = commandBody.replace(token, "", ignoreCase = true).trim()
        }
        commandBody = commandBody.trimStart(',', '.', '!', '?', ' ', '-', ':')

        // User only called Zara's name -> respond warmly & open 12-second follow-up window!
        if (commandBody.length < 2) {
            awaitingFollowUpCommand = true
            followUpExpiresAtMs = System.currentTimeMillis() + 12_000L
            val wakeAck = when (languageCode) {
                "bn" -> if (girlfriendMode) "হ্যাঁ জান, আমি জেগে আছি! বলো কী করব?" else "হ্যাঁ বলো, আমি বৃষ্টি শুনছি!"
                "en" -> if (girlfriendMode) "Yes baby, I'm awake! Tell me!" else "Yes, I'm listening! How can I help?"
                else -> if (girlfriendMode) "हाँ जान, मैं जाग गई हूँ! बोलो क्या करूँ?" else "हाँ बोलो, मैं बृष्टि सुन रही हूँ!"
            }
            voiceController?.speakHindi(wakeAck)
            scheduleWakeWordListen(2600L)
            return
        }

        awaitingFollowUpCommand = false
        isProcessingCommand = true

        // 1. Instant 100% Offline-capable Full Mobile Control command (Open App, Torch, Scroll, Lock, Dial, Volume, Back, Home)
        val deviceCmd = ZaraDeviceCommandHelper.tryExecuteDeviceCommand(
            context = applicationContext,
            rawText = commandBody,
            languageCode = languageCode,
            girlfriendMode = girlfriendMode
        )
        if (deviceCmd.handled) {
            voiceController?.speakHindi(deviceCmd.replyText)
            isProcessingCommand = false
            scheduleWakeWordListen(2600L)
            return
        }

        // 2. Online Gemini AI OR Seamless On-Device Offline Brain when there is no internet!
        serviceScope.launch {
            val userKey = preferences?.userGeminiApiKeyFlow?.first().orEmpty().trim()
            if (userKey.isNotBlank()) {
                voiceController?.configureGeminiApiKey(userKey)
            }
            val hasUserKey = userKey.length >= 16
            try {
                val onlineNow = ZaraOfflineBrain.isInternetAvailable(applicationContext)
                val reply = if (onlineNow) {
                    aiEngine.streamReply(
                        historyMessages = emptyList(),
                        userPrompt = commandBody,
                        userApiKey = userKey,
                        languageCode = languageCode,
                        girlfriendMode = girlfriendMode,
                        onChunk = {}
                    ).ifBlank {
                        ZaraOfflineBrain.generateOfflineReply(
                            context = applicationContext,
                            rawPrompt = commandBody,
                            languageCode = languageCode,
                            girlfriendMode = girlfriendMode,
                            isDeviceOnline = ZaraOfflineBrain.isInternetAvailable(applicationContext),
                            hasUserGeminiKey = hasUserKey
                        )
                    }
                } else {
                    ZaraOfflineBrain.generateOfflineReply(
                        context = applicationContext,
                        rawPrompt = commandBody,
                        languageCode = languageCode,
                        girlfriendMode = girlfriendMode,
                        isDeviceOnline = false,
                        hasUserGeminiKey = hasUserKey
                    )
                }
                if (reply.isNotBlank()) {
                    mainHandler.post {
                        voiceController?.speakHindi(reply)
                    }
                }
            } catch (_: Exception) {
                val stillOnline = ZaraOfflineBrain.isInternetAvailable(applicationContext)
                val fallbackReply = ZaraOfflineBrain.generateOfflineReply(
                    context = applicationContext,
                    rawPrompt = commandBody,
                    languageCode = languageCode,
                    girlfriendMode = girlfriendMode,
                    isDeviceOnline = stillOnline,
                    hasUserGeminiKey = hasUserKey
                )
                mainHandler.post {
                    voiceController?.speakHindi(fallbackReply)
                }
            } finally {
                isProcessingCommand = false
                scheduleWakeWordListen(3400L)
            }
        }
    }

    // --- Floating Perimeter RGB Border + Draggable 3D Zara Orb ---

    private fun attachOrUpdateOverlayViews() {
        val wm = windowManager ?: return
        val colors = resolvePaletteColors(currentStyleKey)

        if (edgeBorderView == null) {
            val border = PerimeterRgbBorderView(this, colors)
            val borderParams = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                overlayWindowType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                borderParams.layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            try {
                wm.addView(border, borderParams)
                edgeBorderView = border
            } catch (_: Exception) {
            }
        } else {
            edgeBorderView?.updateColors(colors)
        }

        if (orbView == null) {
            val density = resources.displayMetrics.density
            val expandedPx = (224f * density).toInt()
            val compactPx = (78f * density).toInt()
            val galaxyView = FloatingGalaxyOrbitView(this, colors) { pkgName ->
                ZaraDeviceCommandHelper.launchAppByPackage(this, pkgName)
            }
            val params = WindowManager.LayoutParams(
                expandedPx,
                expandedPx,
                overlayWindowType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = (24f * density).toInt()
                y = (190f * density).toInt()
            }

            var downX = 0
            var downY = 0
            var touchStartX = 0f
            var touchStartY = 0f
            var dragged = false
            var lastCenterTapMs = 0L

            galaxyView.setOnTouchListener { _, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        downX = params.x
                        downY = params.y
                        touchStartX = event.rawX
                        touchStartY = event.rawY
                        dragged = false
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (event.rawX - touchStartX).toInt()
                        val dy = (event.rawY - touchStartY).toInt()
                        if (abs(dx) > 10 || abs(dy) > 10) dragged = true
                        if (dragged) {
                            params.x = downX + dx
                            params.y = downY + dy
                            try {
                                wm.updateViewLayout(galaxyView, params)
                            } catch (_: Exception) {
                            }
                        }
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        if (!dragged) {
                            val handledOrbitApp = galaxyView.handleTap(event.x, event.y)
                            if (!handledOrbitApp) {
                                val now = System.currentTimeMillis()
                                if (now - lastCenterTapMs < 380L) {
                                    // Double-tap Galaxy core -> open Zara Ai
                                    val launch = Intent(this, MainActivity::class.java).apply {
                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                                    }
                                    startActivity(launch)
                                } else {
                                    // Single-tap Galaxy core -> toggle Orbiting Apps ring vs Compact Galaxy vortex
                                    val nextExpanded = !galaxyView.isOrbitExpanded
                                    galaxyView.setOrbitExpanded(nextExpanded)
                                    val oldSize = params.width
                                    val newSize = if (nextExpanded) expandedPx else compactPx
                                    params.width = newSize
                                    params.height = newSize
                                    params.x += (oldSize - newSize) / 2
                                    params.y += (oldSize - newSize) / 2
                                    try {
                                        wm.updateViewLayout(galaxyView, params)
                                    } catch (_: Exception) {
                                    }
                                }
                                lastCenterTapMs = now
                            }
                        }
                        true
                    }
                    else -> false
                }
            }

            try {
                wm.addView(galaxyView, params)
                orbView = galaxyView
                orbParams = params
            } catch (_: Exception) {
            }
        } else {
            orbView?.updateColors(colors)
        }
    }

    private fun removeOverlayViews() {
        val wm = windowManager
        try {
            edgeBorderView?.let {
                it.stopAnimation()
                wm?.removeView(it)
            }
        } catch (_: Exception) {
        }
        try {
            orbView?.let {
                it.stopAnimation()
                wm?.removeView(it)
            }
        } catch (_: Exception) {
        }
        edgeBorderView = null
        orbView = null
    }

    private fun overlayWindowType(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
    }

    override fun onDestroy() {
        isRunning = false
        runCatching { unregisterReceiver(batteryReceiver) }
        stopWakeWordRecognizer()
        removeOverlayViews()
        voiceController?.release()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun resolvePaletteColors(styleKey: String): IntArray {
        return when (styleKey) {
            "cyan_pink" -> intArrayOf(
                Color.parseColor("#FF00F0FF"),
                Color.parseColor("#FF6366F1"),
                Color.parseColor("#FFFF2E93"),
                Color.parseColor("#FFFFB800"),
                Color.parseColor("#FF00F0FF")
            )
            "emerald_cyan" -> intArrayOf(
                Color.parseColor("#FF00FFA3"),
                Color.parseColor("#FF00E5FF"),
                Color.parseColor("#FF38BDF8"),
                Color.parseColor("#FF10B981"),
                Color.parseColor("#FF00FFA3")
            )
            "royal_gold" -> intArrayOf(
                Color.parseColor("#FFFFB800"),
                Color.parseColor("#FFFF4D8D"),
                Color.parseColor("#FFA855F7"),
                Color.parseColor("#FFFFE066"),
                Color.parseColor("#FFFFB800")
            )
            else -> intArrayOf(
                Color.parseColor("#FFFF2E93"),
                Color.parseColor("#FFFFB800"),
                Color.parseColor("#FF00FFA3"),
                Color.parseColor("#FF00F0FF"),
                Color.parseColor("#FF7C3AED"),
                Color.parseColor("#FFFF2E93")
            )
        }
    }

    companion object {
        private const val CHANNEL_ID = "zara_floating_overlay_channel"
        private const val NOTIFICATION_ID = 7861
        private const val ACTION_STOP = "com.example.action.STOP_FLOATING_OVERLAY"
        private const val EXTRA_STYLE_KEY = "extra_style_key"
        private const val EXTRA_SHOW_OVERLAY = "extra_show_overlay"
        private const val EXTRA_WAKE_WORD_ENABLED = "extra_wake_word_enabled"
        private const val EXTRA_LANGUAGE_CODE = "extra_language_code"
        private const val EXTRA_GIRLFRIEND_MODE = "extra_girlfriend_mode"
        private const val EXTRA_VOICE_PRESET_KEY = "extra_voice_preset_key"
        private const val EXTRA_IS_TRIAL_EXPIRED = "extra_is_trial_expired"
        private const val EXTRA_ELEVEN_LABS_KEY = "extra_eleven_labs_key"
        private const val EXTRA_ELEVEN_LABS_VOICE_ID = "extra_eleven_labs_voice_id"
        private const val EXTRA_GEMINI_API_KEY = "extra_gemini_api_key"

        @Volatile
        var isRunning: Boolean = false
            private set

        @Volatile
        private var foregroundMicBusy: Boolean = false

        @Volatile
        private var foregroundAppVisible: Boolean = true

        @Volatile
        private var foregroundCharacterSleeping: Boolean = false

        fun setForegroundMicBusy(busy: Boolean) {
            foregroundMicBusy = busy
        }

        fun setForegroundAppVisible(visible: Boolean) {
            foregroundAppVisible = visible
        }

        fun setForegroundCharacterSleeping(sleeping: Boolean) {
            foregroundCharacterSleeping = sleeping
        }

        fun start(
            context: Context,
            styleKey: String = "rainbow",
            showOverlay: Boolean = false,
            wakeWordEnabled: Boolean = true,
            languageCode: String = "bn",
            girlfriendMode: Boolean = false,
            voicePresetKey: String = "nanachan",
            isTrialExpired: Boolean = false,
            elevenLabsApiKey: String = "",
            elevenLabsVoiceId: String = "",
            geminiApiKey: String = ""
        ) {
            val hasOverlay = showOverlay && Settings.canDrawOverlays(context)
            val hasMic = wakeWordEnabled && ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED

            if (!hasOverlay && !hasMic) {
                stop(context)
                return
            }

            val intent = Intent(context, ZaraFloatingOverlayService::class.java).apply {
                putExtra(EXTRA_STYLE_KEY, styleKey)
                putExtra(EXTRA_SHOW_OVERLAY, hasOverlay)
                putExtra(EXTRA_WAKE_WORD_ENABLED, hasMic)
                putExtra(EXTRA_LANGUAGE_CODE, languageCode)
                putExtra(EXTRA_GIRLFRIEND_MODE, girlfriendMode)
                putExtra(EXTRA_VOICE_PRESET_KEY, voicePresetKey)
                putExtra(EXTRA_IS_TRIAL_EXPIRED, isTrialExpired)
                putExtra(EXTRA_ELEVEN_LABS_KEY, elevenLabsApiKey)
                putExtra(EXTRA_ELEVEN_LABS_VOICE_ID, elevenLabsVoiceId)
                putExtra(EXTRA_GEMINI_API_KEY, geminiApiKey)
            }
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (_: Exception) {
            }
        }

        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, ZaraFloatingOverlayService::class.java))
            } catch (_: Exception) {
            }
        }
    }
}

/**
 * Stationary Perimeter-Only RGB Edge Lighting View for the Android Launcher / Overlay.
 * Locks the rounded rectangle strictly to the 4 outer edges of the screen while rotating ONLY
 * the SweepGradient shader matrix so colors flow seamlessly around the perimeter.
 */
private class PerimeterRgbBorderView(
    context: Context,
    private var colors: IntArray
) : View(context) {

    private var phase = 0f
    private var running = true
    private val matrix = Matrix()
    private var shader: SweepGradient? = null
    private val rect = RectF()
    private val density = resources.displayMetrics.density

    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 10f * density
        alpha = 115
    }
    private val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4.2f * density
        alpha = 240
    }

    private val ticker = object : Runnable {
        override fun run() {
            if (!running) return
            phase = (phase + 3.2f) % 360f
            invalidate()
            postDelayed(this, 24L)
        }
    }

    init {
        post(ticker)
    }

    fun updateColors(newColors: IntArray) {
        colors = newColors
        rebuildShader(width, height)
        invalidate()
    }

    fun stopAnimation() {
        running = false
        removeCallbacks(ticker)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        rebuildShader(w, h)
    }

    private fun rebuildShader(w: Int, h: Int) {
        if (w <= 0 || h <= 0) return
        shader = SweepGradient(w * 0.5f, h * 0.5f, colors, null)
        glowPaint.shader = shader
        corePaint.shader = shader
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val s = shader ?: return
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        matrix.reset()
        matrix.setRotate(phase, w * 0.5f, h * 0.5f)
        s.setLocalMatrix(matrix)

        val inset = 2.6f * density
        val radius = 32f * density
        rect.set(inset, inset, w - inset, h - inset)
        canvas.drawRoundRect(rect, radius, radius, glowPaint)
        canvas.drawRoundRect(rect, radius, radius, corePaint)
    }
}

/**
 * Transparent-background Luminous Galaxy Spiral Animation with Real Installed Main Phone Apps
 * orbiting smoothly around the Galaxy core over the Android Home Launcher.
 * Shows ZERO solid background and ZERO character on the phone launcher — purely customizable Galaxy!
 */
private class FloatingGalaxyOrbitView(
    context: Context,
    private var galaxyColors: IntArray,
    private val onLaunchApp: (String) -> Unit
) : View(context) {

    private data class OrbitAppNode(
        val packageName: String,
        val label: String,
        val iconBitmap: Bitmap,
        var lastX: Float = 0f,
        var lastY: Float = 0f
    )

    private var phase = 0f
    private var running = true
    var isOrbitExpanded: Boolean = true
        private set

    private val matrix = Matrix()
    private var shader: SweepGradient? = null
    private val clipPath = Path()
    private val density = resources.displayMetrics.density
    private val destRect = RectF()
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    private val orbitRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.6f * density
        alpha = 135
    }
    private val spiralPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 2.4f * density
    }
    private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val coreGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val iconRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.8f * density
    }

    private val starSpecs: List<Triple<Float, Float, Float>> = List(42) { i ->
        val angle = (i * 137.5f) % 360f
        val radiusFrac = 0.14f + ((i * 29) % 80) / 100f
        val sizePx = (1.0f + (i % 3) * 0.85f) * density
        Triple(angle, radiusFrac, sizePx)
    }

    private val orbitApps: List<OrbitAppNode> = loadPriorityLauncherApps(context)

    private val ticker = object : Runnable {
        override fun run() {
            if (!running) return
            phase = (phase + 1.45f) % 360f
            invalidate()
            postDelayed(this, 28L)
        }
    }

    init {
        setBackgroundColor(Color.TRANSPARENT)
        post(ticker)
    }

    private fun loadPriorityLauncherApps(ctx: Context): List<OrbitAppNode> {
        val all = ZaraDeviceCommandHelper.getInstalledLaunchableApps(ctx, limit = 80)
        val priorityKeywords = listOf(
            "whatsapp", "youtube", "chrome", "phone", "dialer", "camera",
            "instagram", "gallery", "photos", "settings", "messages", "facebook", "maps", "play store"
        )
        val prioritized = all.sortedBy { app ->
            val l = app.label.lowercase(Locale.ROOT)
            val idx = priorityKeywords.indexOfFirst { it in l || it in app.packageName.lowercase(Locale.ROOT) }
            if (idx >= 0) idx else 100
        }.take(8)

        val iconSizePx = (34f * density).toInt().coerceAtLeast(48)
        return prioritized.mapNotNull { item ->
            try {
                val bmp = Bitmap.createBitmap(iconSizePx, iconSizePx, Bitmap.Config.ARGB_8888)
                val c = Canvas(bmp)
                item.icon.setBounds(0, 0, iconSizePx, iconSizePx)
                item.icon.draw(c)
                OrbitAppNode(item.packageName, item.label, bmp)
            } catch (_: Exception) {
                null
            }
        }
    }

    fun setOrbitExpanded(expanded: Boolean) {
        isOrbitExpanded = expanded
        invalidate()
    }

    fun updateColors(newColors: IntArray) {
        galaxyColors = newColors
        rebuildShader(width, height)
        invalidate()
    }

    fun stopAnimation() {
        running = false
        removeCallbacks(ticker)
    }

    fun handleTap(x: Float, y: Float): Boolean {
        if (!isOrbitExpanded) return false
        val hitRadius = 24f * density
        for (node in orbitApps) {
            val dx = x - node.lastX
            val dy = y - node.lastY
            if (dx * dx + dy * dy <= hitRadius * hitRadius) {
                onLaunchApp(node.packageName)
                return true
            }
        }
        return false
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        rebuildShader(w, h)
    }

    private fun rebuildShader(w: Int, h: Int) {
        if (w <= 0 || h <= 0) return
        shader = SweepGradient(w * 0.5f, h * 0.5f, galaxyColors, null)
        orbitRingPaint.shader = shader
        spiralPaint.shader = shader
        iconRingPaint.shader = shader
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width * 0.5f
        val cy = height * 0.5f
        val maxR = minOf(cx, cy) - 4f * density
        if (maxR <= 8f) return

        val coreRadius = if (isOrbitExpanded) maxR * 0.34f else maxR * 0.78f

        shader?.let { s ->
            matrix.reset()
            matrix.setRotate(phase * 2.2f, cx, cy)
            s.setLocalMatrix(matrix)
        }

        // 1. Transparent-background luminous Galaxy nebula halo (NO opaque card!)
        val c0 = galaxyColors.firstOrNull() ?: Color.CYAN
        val c1 = galaxyColors.getOrElse(1) { Color.MAGENTA }
        val c2 = galaxyColors.getOrElse(2) { Color.BLUE }

        coreGlowPaint.shader = android.graphics.RadialGradient(
            cx, cy, coreRadius * 1.45f,
            intArrayOf(
                Color.argb(235, 255, 255, 255),
                Color.argb(180, Color.red(c0), Color.green(c0), Color.blue(c0)),
                Color.argb(95, Color.red(c1), Color.green(c1), Color.blue(c1)),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.24f, 0.62f, 1f),
            android.graphics.Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, coreRadius * 1.45f, coreGlowPaint)

        // 2. Rotating 3-arm logarithmic Galaxy spiral arms
        val armCount = 3
        for (arm in 0 until armCount) {
            val baseDeg = arm * (360f / armCount) + phase * 1.8f
            val path = Path()
            for (step in 0..22) {
                val t = step / 22f
                val r = coreRadius * (0.14f + t * 1.05f)
                val rad = Math.toRadians((baseDeg + t * 165f).toDouble())
                val px = cx + (kotlin.math.cos(rad) * r).toFloat()
                val py = cy + (kotlin.math.sin(rad) * r).toFloat()
                if (step == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            spiralPaint.alpha = 200
            canvas.drawPath(path, spiralPaint)
        }

        // 3. Swirling Galaxy stardust particles
        starSpecs.forEachIndexed { idx, (angleDeg, radFrac, sz) ->
            val r = (if (isOrbitExpanded) maxR * 0.88f else maxR * 0.92f) * radFrac
            val rad = Math.toRadians((angleDeg + phase * (0.9f + (idx % 3) * 0.35f)).toDouble())
            val sx = cx + (kotlin.math.cos(rad) * r).toFloat()
            val sy = cy + (kotlin.math.sin(rad) * r).toFloat()
            val starColor = when (idx % 3) {
                0 -> Color.WHITE
                1 -> c0
                else -> c2
            }
            starPaint.color = starColor
            starPaint.alpha = 150 + ((idx * 17) % 105)
            canvas.drawCircle(sx, sy, sz, starPaint)
        }

        // 4. Real Installed Main Phone Apps Orbiting Around the Galaxy!
        if (isOrbitExpanded && orbitApps.isNotEmpty()) {
            val orbitR = maxR * 0.74f
            canvas.drawCircle(cx, cy, orbitR, orbitRingPaint)

            val iconHalf = 17.5f * density
            val count = orbitApps.size
            orbitApps.forEachIndexed { idx, node ->
                val deg = (idx * (360f / count)) + phase * 0.65f
                val rad = Math.toRadians(deg.toDouble())
                val ax = cx + (kotlin.math.cos(rad) * orbitR).toFloat()
                val ay = cy + (kotlin.math.sin(rad) * orbitR).toFloat()
                node.lastX = ax
                node.lastY = ay

                // Soft translucent halo behind each orbiting app icon
                starPaint.color = Color.argb(130, 10, 12, 28)
                canvas.drawCircle(ax, ay, iconHalf + 2.5f * density, starPaint)

                canvas.save()
                clipPath.reset()
                clipPath.addCircle(ax, ay, iconHalf, Path.Direction.CW)
                canvas.clipPath(clipPath)
                destRect.set(ax - iconHalf, ay - iconHalf, ax + iconHalf, ay + iconHalf)
                canvas.drawBitmap(node.iconBitmap, null, destRect, bitmapPaint)
                canvas.restore()

                canvas.drawCircle(ax, ay, iconHalf + 1.5f * density, iconRingPaint)
            }
        }
    }
}
