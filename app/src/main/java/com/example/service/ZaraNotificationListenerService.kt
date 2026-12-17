package com.example.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.data.BOOTSTRAPPED_ADMIN_EMAIL
import com.example.data.HindiVoiceController
import com.example.data.ZaraPreferences
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Play-Policy Compliant Smart Notification Reader for Zara Ai (SUPER ADMIN EXCLUSIVE):
 * Detects incoming notifications from WhatsApp, Instagram, Facebook, Messenger, Telegram,
 * Snapchat, Gmail, SMS, and other messaging/social apps ONLY on the Super Admin's account,
 * and announces sender + app aloud via Zara's strictly female voice!
 * Regular users NEVER trigger notification speech on their accounts.
 */
class ZaraNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var voiceController: HindiVoiceController? = null
    private var preferences: ZaraPreferences? = null
    private val recentAnnouncementTimes = ConcurrentHashMap<String, Long>()

    override fun onCreate() {
        super.onCreate()
        instanceRef = WeakReference(this)
        preferences = ZaraPreferences(applicationContext)
        voiceController = HindiVoiceController(applicationContext)
        serviceScope.launch {
            preferences?.notificationReaderEnabledFlow?.collect { enabled ->
                if (!enabled) {
                    voiceController?.stopSpeaking()
                }
            }
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val authUser = Firebase.auth.currentUser ?: return
        val pkg = sbn.packageName ?: return
        if (pkg == packageName || pkg == "android" || pkg == "com.android.systemui") return

        val notification = sbn.notification ?: return
        val flags = notification.flags
        // Skip ongoing foreground notifications & group summaries so Zara only reads real new alerts
        if ((flags and Notification.FLAG_ONGOING_EVENT) != 0) return
        if ((flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extras = notification.extras ?: return
        val rawTitle = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val rawConversation = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()?.trim().orEmpty()
        val rawSubText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()
        val rawText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()

        val senderName = when {
            rawConversation.isNotBlank() && rawTitle.isNotBlank() && !rawTitle.equals(rawConversation, ignoreCase = true) ->
                "$rawTitle ($rawConversation)"
            rawTitle.isNotBlank() -> rawTitle
            rawSubText.isNotBlank() -> rawSubText
            else -> ""
        }.take(60)

        if (senderName.isBlank() && rawText.isBlank()) return

        // Smart 6-second deduplication per app+sender to prevent spam
        val dedupeKey = "$pkg|$senderName"
        val now = System.currentTimeMillis()
        val lastAt = recentAnnouncementTimes[dedupeKey] ?: 0L
        if (now - lastAt < 6_000L) return
        recentAnnouncementTimes[dedupeKey] = now

        val appLabel = resolveFriendlyAppName(pkg)
        val isSocialApp = isSocialOrMessagingApp(pkg)

        serviceScope.launch {
            val prefs = preferences ?: return@launch
            // STRICT SUPER-ADMIN-ONLY GATE: Regular user accounts MUST NEVER hear incoming message alerts!
            val isBootstrappedAdmin = authUser.email?.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) == true &&
                authUser.isEmailVerified
            val verifiedAdminUid = prefs.verifiedAdminUidFlow.first()
            val isSuperAdmin = isBootstrappedAdmin ||
                (verifiedAdminUid.isNotBlank() && verifiedAdminUid == authUser.uid)
            if (!isSuperAdmin) return@launch

            val readerEnabled = prefs.notificationReaderEnabledFlow.first()
            val voiceOn = prefs.voiceFeatureActiveFlow.first()
            val autoSpeak = prefs.autoSpeakHindiFlow.first()
            if (!readerEnabled || !voiceOn || !autoSpeak) return@launch

            val lang = prefs.appLanguageFlow.first().lowercase(Locale.ROOT)
            val voicePreset = prefs.voicePresetFlow.first()
            val gfMode = prefs.girlfriendModeFlow.first()
            val elevenKey = prefs.elevenLabsApiKeyFlow.first()
            val geminiKey = prefs.userGeminiApiKeyFlow.first()

            voiceController?.configureGeminiApiKey(geminiKey)
            voiceController?.configureElevenLabs(elevenKey, "")
            voiceController?.applyVoicePreset(voicePreset)
            voiceController?.setLanguage(lang)
            voiceController?.setGirlfriendMode(gfMode)

            val announcement = buildAnnouncementLine(
                lang = lang,
                appName = appLabel,
                senderName = senderName,
                isSocial = isSocialApp
            )
            voiceController?.speakHindi(announcement)
        }
    }

    private fun buildAnnouncementLine(
        lang: String,
        appName: String,
        senderName: String,
        isSocial: Boolean
    ): String {
        val cleanSender = senderName
            .replace(Regex("\\d+\\s+new\\s+messages?", RegexOption.IGNORE_CASE), "")
            .trim()

        return when (lang) {
            "bn" -> when {
                cleanSender.isNotBlank() && isSocial ->
                    "$appName থেকে $cleanSender অ্যাকাউন্ট থেকে একটি নতুন মেসেজ এসেছে।"
                cleanSender.isNotBlank() ->
                    "$appName অ্যাপ থেকে $cleanSender এর একটি নতুন নোটিফিকেশন এসেছে।"
                else ->
                    "$appName অ্যাপ থেকে একটি নতুন মেসেজ এসেছে।"
            }
            "en" -> when {
                cleanSender.isNotBlank() && isSocial ->
                    "You have a new message on $appName from $cleanSender."
                cleanSender.isNotBlank() ->
                    "New notification from $appName by $cleanSender."
                else ->
                    "You have a new notification from $appName."
            }
            "hinglish" -> when {
                cleanSender.isNotBlank() && isSocial ->
                    "$appName par $cleanSender account se naya message aaya hai."
                cleanSender.isNotBlank() ->
                    "$appName app par $cleanSender ka notification aaya hai."
                else ->
                    "$appName se naya message aaya hai."
            }
            else -> when {
                cleanSender.isNotBlank() && isSocial ->
                    "$appName पर $cleanSender अकाउंट से नया मैसेज आया है।"
                cleanSender.isNotBlank() ->
                    "$appName ऐप से $cleanSender का नया नोटिफिकेशन आया है।"
                else ->
                    "$appName ऐप से नया मैसेज आया है।"
            }
        }
    }

    private fun isSocialOrMessagingApp(pkg: String): Boolean {
        val p = pkg.lowercase(Locale.ROOT)
        return listOf(
            "whatsapp", "instagram", "facebook", "orca", "messenger",
            "telegram", "snapchat", "twitter", "x.", "discord",
            "linkedin", "viber", "signal", "messaging", "mms", "gmail"
        ).any { it in p }
    }

    private fun resolveFriendlyAppName(pkg: String): String {
        return when (pkg.lowercase(Locale.ROOT)) {
            "com.whatsapp" -> "WhatsApp"
            "com.whatsapp.w4b" -> "WhatsApp Business"
            "com.instagram.android" -> "Instagram"
            "com.facebook.katana", "com.facebook.lite" -> "Facebook"
            "com.facebook.orca", "com.facebook.mlite" -> "Messenger"
            "org.telegram.messenger", "org.telegram.messenger.web" -> "Telegram"
            "com.snapchat.android" -> "Snapchat"
            "com.twitter.android" -> "X"
            "com.google.android.gm" -> "Gmail"
            "com.google.android.apps.messaging" -> "Messages"
            "com.google.android.youtube" -> "YouTube"
            "com.discord" -> "Discord"
            "com.linkedin.android" -> "LinkedIn"
            else -> try {
                val pm = packageManager
                val appInfo = pm.getApplicationInfo(pkg, 0)
                pm.getApplicationLabel(appInfo).toString().ifBlank { pkg }
            } catch (_: Exception) {
                pkg.substringAfterLast('.')
            }
        }
    }

    override fun onDestroy() {
        if (instanceRef?.get() === this) {
            instanceRef = null
        }
        voiceController?.release()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var instanceRef: WeakReference<ZaraNotificationListenerService>? = null

        fun stopCurrentAnnouncement() {
            instanceRef?.get()?.voiceController?.stopSpeaking()
        }

        fun isNotificationAccessEnabled(context: Context): Boolean {
            return try {
                val flat = Settings.Secure.getString(
                    context.contentResolver,
                    "enabled_notification_listeners"
                ).orEmpty()
                val expected = ComponentName(context, ZaraNotificationListenerService::class.java).flattenToString()
                flat.contains(expected) || flat.contains(context.packageName)
            } catch (_: Exception) {
                false
            }
        }

        fun openNotificationAccessSettings(context: Context) {
            try {
                val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
            } catch (_: Exception) {
                try {
                    context.startActivity(Intent(Settings.ACTION_SETTINGS).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    })
                } catch (_: Exception) {
                }
            }
        }
    }
}
