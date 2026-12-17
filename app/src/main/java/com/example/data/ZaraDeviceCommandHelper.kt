package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.BatteryManager
import android.provider.Settings
import com.example.service.ZaraDeviceAdminReceiver
import com.example.service.ZaraPhoneControlAccessibilityService
import java.util.Locale

data class InstalledAppItem(
    val label: String,
    val packageName: String,
    val icon: Drawable
)

data class DeviceCommandResult(
    val handled: Boolean,
    val replyText: String = "",
    val launchedAppName: String? = null,
    val flashlightState: Boolean? = null
)

/**
 * Real Android Device Controller for Zara Ai:
 * - Flashlight ON/OFF via CameraManager.setTorchMode
 * - Query & Launch ANY installed app via PackageManager
 * - Navigate to Device Home Screen via standard ACTION_MAIN / CATEGORY_HOME intent
 * - Play-compliant Lock / Accessibility settings guidance
 */
object ZaraDeviceCommandHelper {

    @Volatile
    var isTorchOn: Boolean = false
        private set

    fun setFlashlight(context: Context, enable: Boolean): Boolean {
        return try {
            val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
                ?: return false
            val backCameraWithFlash = cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val lensFacing = chars.get(CameraCharacteristics.LENS_FACING)
                hasFlash && lensFacing == CameraCharacteristics.LENS_FACING_BACK
            } ?: cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return false

            cameraManager.setTorchMode(backCameraWithFlash, enable)
            isTorchOn = enable
            true
        } catch (_: Exception) {
            false
        }
    }

    fun toggleFlashlight(context: Context): Boolean {
        val next = !isTorchOn
        return if (setFlashlight(context, next)) next else isTorchOn
    }

    fun goToDeviceHomeScreen(context: Context): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openLockScreenSettings(context: Context): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            try {
                val fallback = Intent(Settings.ACTION_SETTINGS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(fallback)
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    fun getInstalledLaunchableApps(context: Context, limit: Int = 24): List<InstalledAppItem> {
        return try {
            val pm = context.packageManager
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val resolved = pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
            resolved
                .mapNotNull { info ->
                    val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                    if (pkg == context.packageName) return@mapNotNull null
                    val label = info.loadLabel(pm)?.toString()?.trim().orEmpty()
                    if (label.isBlank()) return@mapNotNull null
                    val icon = info.loadIcon(pm) ?: return@mapNotNull null
                    InstalledAppItem(label = label, packageName = pkg, icon = icon)
                }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase(Locale.ROOT) }
                .take(limit)
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun launchAppByPackage(context: Context, packageName: String): Boolean {
        return try {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)?.apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            } ?: return false
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun launchInstalledAppByName(context: Context, spokenQuery: String): InstalledAppItem? {
        val cleaned = spokenQuery.lowercase(Locale.ROOT)
        val apps = getInstalledLaunchableApps(context, limit = 120)
        if (apps.isEmpty()) return null

        // Common alias map (Hindi / Bengali / English spoken names)
        val aliases = mapOf(
            "youtube" to listOf("youtube", "यूट्यूब", "ইউটিউব"),
            "whatsapp" to listOf("whatsapp", "व्हाट्सएप", "হোয়াটসঅ্যাপ"),
            "chrome" to listOf("chrome", "क्रोम", "ক্রোম", "browser"),
            "camera" to listOf("camera", "कैमरा", "ক্যামেরা"),
            "calculator" to listOf("calculator", "कैलकुलेटर", "ক্যালকুলেটর"),
            "settings" to listOf("settings", "सेटिंग", "সেটিংস"),
            "instagram" to listOf("instagram", "इंस्टाग्राम", "ইনস্টাগ্রাম", "insta"),
            "facebook" to listOf("facebook", "फेसबुक", "ফেসবুক"),
            "maps" to listOf("maps", "मैप्स", "ম্যাপ"),
            "gallery" to listOf("gallery", "photos", "गैलरी", "গ্যালারি"),
            "play store" to listOf("play store", "प्ले स्टोर", "প্লে স্টোর"),
            "clock" to listOf("clock", "alarm", "अलार्म", "ঘড়ি")
        )

        var targetKeyword: String? = null
        for ((engName, variants) in aliases) {
            if (variants.any { it in cleaned }) {
                targetKeyword = engName
                break
            }
        }

        val match = if (targetKeyword != null) {
            apps.firstOrNull { it.label.lowercase(Locale.ROOT).contains(targetKeyword) }
        } else {
            apps.firstOrNull { app ->
                val l = app.label.lowercase(Locale.ROOT)
                l.length >= 3 && (cleaned.contains(l) || l.contains(cleaned))
            }
        }

        return if (match != null && launchAppByPackage(context, match.packageName)) match else null
    }

    /**
     * Parses natural Hindi / Bengali / English voice & text commands for phone controls!
     */
    fun tryExecuteDeviceCommand(
        context: Context,
        rawText: String,
        languageCode: String,
        girlfriendMode: Boolean
    ): DeviceCommandResult {
        val text = rawText.trim().lowercase(Locale.ROOT)
        val babe = if (girlfriendMode) {
            when (languageCode) {
                "bn" -> "জান, "
                "en" -> "Baby, "
                else -> "जान, "
            }
        } else ""

        // 1. Flashlight ON
        val wantsFlash = listOf("flash", "torch", "टॉर्च", "फ्लैश", "ফ্ল্যাশ", "টর্চ", "लाइट").any { it in text }
        val wantsOff = listOf("off", "band", "बंद", "বন্ধ", "নিভাও", "close").any { it in text }
        val wantsOn = listOf("on", "chalu", "jala", "जला", "चालू", "জ্বালাও", "অন", "খোলো").any { it in text }

        if (wantsFlash) {
            val enable = if (wantsOff) false else if (wantsOn) true else !isTorchOn
            val ok = setFlashlight(context, enable)
            val reply = if (ok) {
                when (languageCode) {
                    "bn" -> if (enable) "${babe}ফ্ল্যাশলাইট জ্বালিয়ে দিয়েছি!" else "${babe}ফ্ল্যাশলাইট বন্ধ করে দিয়েছি!"
                    "en" -> if (enable) "${babe}Flashlight is now ON!" else "${babe}Flashlight is now OFF!"
                    else -> if (enable) "${babe}मैंने टॉर्च चालू कर दी है!" else "${babe}मैंने टॉर्च बंद कर दी है!"
                }
            } else {
                when (languageCode) {
                    "bn" -> "দুঃখিত, এই ফোনে ফ্ল্যাশলাইট কন্ট্রোল করা যায়নি।"
                    "en" -> "Sorry, flashlight hardware is not available on this device."
                    else -> "माफ़ करना, इस डिवाइस पर फ्लैशलाइट उपलब्ध नहीं है।"
                }
            }
            return DeviceCommandResult(handled = true, replyText = reply, flashlightState = if (ok) enable else null)
        }

        // 2. Scroll Down across ANY open app (YouTube, Reels, Instagram, Chrome, WhatsApp, etc.)
        val wantsScrollDown = listOf(
            "scroll down", "niche scroll", "niche karo", "नीचे स्क्रॉल", "नीचे करो",
            "স্ক্রল ডাউন", "নিচে স্ক্রল", "নিচে নামাও", "next reel", "next video", "अगला वीडियो"
        ).any { it in text }
        if (wantsScrollDown) {
            if (ZaraPhoneControlAccessibilityService.scrollDown()) {
                val reply = when (languageCode) {
                    "bn" -> "${babe}নিচে স্ক্রল করে দিয়েছি!"
                    "en" -> "${babe}Scrolled down!"
                    else -> "${babe}नीचे स्क्रॉल कर दिया है!"
                }
                return DeviceCommandResult(handled = true, replyText = reply)
            } else {
                ZaraPhoneControlAccessibilityService.openAccessibilitySettings(context)
                val reply = when (languageCode) {
                    "bn" -> "যেকোনো অ্যাপে স্ক্রল করতে Accessibility Settings থেকে Brsti Ai অন করে দাও!"
                    "en" -> "Please turn ON Brsti Ai in Accessibility Settings so I can scroll in any app!"
                    else -> "किसी भी ऐप में स्क्रॉल करने के लिए Accessibility Settings में Brsti Ai चालू कर दो!"
                }
                return DeviceCommandResult(handled = true, replyText = reply)
            }
        }

        // 3. Scroll Up across ANY open app
        val wantsScrollUp = listOf(
            "scroll up", "upar scroll", "upar karo", "ऊपर स्क्रॉल", "ऊपर करो",
            "স্ক্রল আপ", "উপরে স্ক্রল", "উপরে ওঠাও"
        ).any { it in text }
        if (wantsScrollUp) {
            if (ZaraPhoneControlAccessibilityService.scrollUp()) {
                val reply = when (languageCode) {
                    "bn" -> "${babe}উপরে স্ক্রল করে দিয়েছি!"
                    "en" -> "${babe}Scrolled up!"
                    else -> "${babe}ऊपर स्क्रॉल कर दिया है!"
                }
                return DeviceCommandResult(handled = true, replyText = reply)
            } else {
                ZaraPhoneControlAccessibilityService.openAccessibilitySettings(context)
                val reply = when (languageCode) {
                    "bn" -> "স্ক্রল কন্ট্রোলের জন্য Accessibility থেকে Brsti Ai অন করো!"
                    "en" -> "Please enable Brsti Ai in Accessibility Settings to scroll!"
                    else -> "स्क्रॉल करने के लिए Accessibility में Brsti Ai ऑन कर दो!"
                }
                return DeviceCommandResult(handled = true, replyText = reply)
            }
        }

        // 4. Instant Phone Screen Lock via DevicePolicyManager OR Accessibility GLOBAL_ACTION_LOCK_SCREEN
        val wantsLock = listOf(
            "lock phone", "phone lock", "lock screen", "screen lock",
            "स्क्रीन लॉक", "फ़ोन लॉक", "फोन लॉक", "फों लॉक", "ফোন লক", "স্ক্রিন লক", "মোবাইল লক"
        ).any { it in text }
        if (wantsLock) {
            if (ZaraDeviceAdminReceiver.tryLockScreenNow(context) || ZaraPhoneControlAccessibilityService.lockPhoneScreen()) {
                val reply = when (languageCode) {
                    "bn" -> "${babe}ফোন লক করে দিচ্ছি!"
                    "en" -> "${babe}Locking your phone now!"
                    else -> "${babe}फ़ोन लॉक कर रही हूँ!"
                }
                return DeviceCommandResult(handled = true, replyText = reply)
            } else {
                runCatching { context.startActivity(ZaraDeviceAdminReceiver.requestLockAdminIntent(context)) }
                val reply = when (languageCode) {
                    "bn" -> "ফোন লক করার জন্য Device Admin অনুমতি অন করে দাও! আমি কখনোই পিন বা ফিঙ্গারপ্রিন্ট বাইপাস করব না।"
                    "en" -> "Please authorize Brsti Screen Lock permission so I can lock your screen on voice command!"
                    else -> "फ़ोन लॉक करने के लिए Screen Lock अनुमति ऑन कर दो!"
                }
                return DeviceCommandResult(handled = true, replyText = reply)
            }
        }

        // 4b. Galaxy Orbit Launcher Voice Controls (Stop / Start / Hide Icons / Show Icons / Pages)
        val wantsStopOrbit = listOf(
            "ঘোরানো বন্ধ", "ঘোরানো থামাও", "অরবিট বন্ধ", "stop orbit", "orbit off", "orbit band", "घूमना बंद", "ऑर्बिट बंद"
        ).any { it in text }
        if (wantsStopOrbit) {
            ZaraOrbitStateBus.setOrbitRotating(false)
            val reply = when (languageCode) {
                "bn" -> "ঠিক আছে, গ্যালাক্সি অরবিট ঘোরানো বন্ধ করে দিয়েছি!"
                "en" -> "Done! I have stopped the galaxy orbit rotation."
                else -> "ठीक है, मैंने गैलेक्सी ऑर्बिट घुमाना बंद कर दिया है!"
            }
            return DeviceCommandResult(handled = true, replyText = reply)
        }

        val wantsStartOrbit = listOf(
            "আবার ঘোরাও", "ঘোরাও", "অরবিট চালু", "start orbit", "orbit on", "orbit chalu", "फिर से घुमाओ", "ऑर्बिट चालू"
        ).any { it in text }
        if (wantsStartOrbit) {
            ZaraOrbitStateBus.setOrbitIconsVisible(true)
            ZaraOrbitStateBus.setOrbitRotating(true)
            val reply = when (languageCode) {
                "bn" -> "আবার গ্যালাক্সি অরবিট ঘোরানো চালু করে দিয়েছি!"
                "en" -> "Galaxy orbit rotation is spinning again!"
                else -> "गैलेक्सी ऑर्बिट फिर से घूमने लगा है!"
            }
            return DeviceCommandResult(handled = true, replyText = reply)
        }

        val wantsHideIcons = listOf(
            "আইকন বন্ধ", "আইকন লুকাও", "hide icons", "hide app icons", "icon band", "आइकन बंद", "आइकन छुपाओ"
        ).any { it in text }
        if (wantsHideIcons) {
            ZaraOrbitStateBus.setOrbitIconsVisible(false)
            val reply = when (languageCode) {
                "bn" -> "সব অ্যাপের আইকন লুকিয়ে দিয়েছি, কোনো অ্যাপ আনইনস্টল করা হয়নি!"
                "en" -> "Hidden all orbit app icons without uninstalling any apps!"
                else -> "सभी ऐप आइकन छुपा दिए हैं, कोई भी ऐप अनइंस्टॉल नहीं हुआ!"
            }
            return DeviceCommandResult(handled = true, replyText = reply)
        }

        val wantsShowIcons = listOf(
            "আইকন দেখাও", "আইকন চালু", "show icons", "show apps", "आइकन दिखाओ"
        ).any { it in text }
        if (wantsShowIcons) {
            ZaraOrbitStateBus.setOrbitIconsVisible(true)
            val reply = when (languageCode) {
                "bn" -> "সব অ্যাপের আইকন আবার দেখাচ্ছি!"
                "en" -> "Showing all orbit app icons again!"
                else -> "सभी ऐप आइकन फिर से दिखा दिए हैं!"
            }
            return DeviceCommandResult(handled = true, replyText = reply)
        }

        if (listOf("next page", "পরের পেজ", "अगला पेज").any { it in text }) {
            ZaraOrbitStateBus.nextPage(12)
            return DeviceCommandResult(
                handled = true,
                replyText = if (languageCode == "bn") "পরের পেজে চলে এসেছি!" else "Moved to next launcher page!"
            )
        }
        if (listOf("previous page", "আগের পেজ", "पिछला पेज").any { it in text }) {
            ZaraOrbitStateBus.previousPage(12)
            return DeviceCommandResult(
                handled = true,
                replyText = if (languageCode == "bn") "আগের পেজে ফিরে এসেছি!" else "Moved to previous launcher page!"
            )
        }

        // 4c. Live Real Battery Status Readout
        val wantsBattery = listOf(
            "battery", "ব্যাটারি", "চার্জ কত", "बैटरी", "चार्ज कितना"
        ).any { it in text }
        if (wantsBattery) {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            val pct = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
            val charging = bm?.isCharging == true
            val reply = if (pct in 0..100) {
                when (languageCode) {
                    "bn" -> if (charging) "তোমার ফোনে এখন $pct শতাংশ চার্জ আছে এবং চার্জিং চলছে।" else "তোমার ফোনে এখন $pct শতাংশ ব্যাটারি আছে।"
                    "en" -> if (charging) "Your battery is at $pct percent and currently charging." else "Your battery is currently at $pct percent."
                    else -> if (charging) "तुम्हारे फ़ोन में अभी $pct प्रतिशत बैटरी है और चार्जिंग चालू है।" else "तुम्हारे फ़ोन में अभी $pct प्रतिशत बैटरी बची है।"
                }
            } else {
                when (languageCode) {
                    "bn" -> "এই মুহূর্তে ব্যাটারির তথ্য পড়া যায়নি।"
                    "en" -> "Battery status is currently unavailable."
                    else -> "अभी बैटरी की जानकारी उपलब्ध नहीं है।"
                }
            }
            return DeviceCommandResult(handled = true, replyText = reply)
        }

        // 5. Go Back / Recents / Notifications / Screenshot
        if (listOf("go back", "back karo", "वापस जाओ", "बैक करो", "পিছনে যাও", "ব্যাক করো").any { it in text }) {
            if (ZaraPhoneControlAccessibilityService.goBack()) {
                val reply = when (languageCode) {
                    "bn" -> "${babe}ব্যাক করে দিয়েছি!"
                    "en" -> "${babe}Going back!"
                    else -> "${babe}वापस आ गई हूँ!"
                }
                return DeviceCommandResult(handled = true, replyText = reply)
            }
        }
        if (listOf("recent app", "recents", "রিসেন্ট", "रीसेंट").any { it in text }) {
            if (ZaraPhoneControlAccessibilityService.openRecents()) {
                val reply = when (languageCode) {
                    "bn" -> "${babe}রিসেন্ট অ্যাপস খুলে দিয়েছি!"
                    "en" -> "${babe}Opened recent apps!"
                    else -> "${babe}Recent apps खोल दिए हैं!"
                }
                return DeviceCommandResult(handled = true, replyText = reply)
            }
        }
        if (listOf("notification panel", "notifications kholo", "নোটিফিকেশন খোলো", "नोटिफिकेशन खोलो").any { it in text }) {
            if (ZaraPhoneControlAccessibilityService.openNotifications()) {
                val reply = when (languageCode) {
                    "bn" -> "${babe}নোটিফিকেশন প্যানেল খুলে দিয়েছি!"
                    "en" -> "${babe}Opened the notification panel!"
                    else -> "${babe}Notification panel खोल दिया है!"
                }
                return DeviceCommandResult(handled = true, replyText = reply)
            }
        }
        if (listOf("screenshot", "स्क्रीनशॉट", "স্ক্রিনশট").any { it in text }) {
            if (ZaraPhoneControlAccessibilityService.takeScreenshot()) {
                val reply = when (languageCode) {
                    "bn" -> "${babe}স্ক্রিনশট নিয়ে নিয়েছি!"
                    "en" -> "${babe}Screenshot captured!"
                    else -> "${babe}स्क्रीनशॉट ले लिया है!"
                }
                return DeviceCommandResult(handled = true, replyText = reply)
            }
        }

        // 6. Volume Up / Volume Down / Mute via Android AudioManager
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        if (audioManager != null) {
            if (listOf("volume up", "aawaz badhao", "आवाज़ बढ़ाओ", "ভলিউম বাড়াও", "সাউন্ড বাড়াও").any { it in text }) {
                audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
                val reply = when (languageCode) {
                    "bn" -> "${babe}ভলিউম বাড়িয়ে দিয়েছি!"
                    "en" -> "${babe}Volume turned up!"
                    else -> "${babe}आवाज़ बढ़ा दी है!"
                }
                return DeviceCommandResult(handled = true, replyText = reply)
            }
            if (listOf("volume down", "aawaz kam", "आवाज़ कम", "ভলিউম কমাও", "সাউন্ড কমাও").any { it in text }) {
                audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
                val reply = when (languageCode) {
                    "bn" -> "${babe}ভলিউম কমিয়ে দিয়েছি!"
                    "en" -> "${babe}Volume lowered!"
                    else -> "${babe}आवाज़ कम कर दी है!"
                }
                return DeviceCommandResult(handled = true, replyText = reply)
            }
        }

        // 7. Go to Home Screen
        val wantsHome = listOf("home screen", "होम स्क्रीन", "হোম স্ক্রিন", "go home", "launcher").any { it in text }
        if (wantsHome) {
            if (!ZaraPhoneControlAccessibilityService.goHome()) {
                goToDeviceHomeScreen(context)
            }
            val reply = when (languageCode) {
                "bn" -> "${babe}হোম স্ক্রিনে নিয়ে যাচ্ছি!"
                "en" -> "${babe}Taking you to the Home Screen!"
                else -> "${babe}मैं तुम्हें होम स्क्रीन पर ले जा रही हूँ!"
            }
            return DeviceCommandResult(handled = true, replyText = reply)
        }

        // 8. YouTube Direct Search / Play Voice Command ("youtube pe <query> chalao" / "ইউটিউবে <query>")
        val wantsYoutubeSearch = listOf(
            "youtube pe ", "youtube par ", "youtube mein ", "youtube me ", "on youtube ",
            "ইউটিউবে ", "यूट्यूब पर ", "यूट्यूब में ", "play on youtube "
        ).firstOrNull { it in text }
        if (wantsYoutubeSearch != null) {
            val query = rawText.substringAfter(wantsYoutubeSearch, "")
                .replace(Regex("(?i)(chalao|search karo|play karo|बजाओ|चलाओ|সার্চ করো|চালাও)"), "")
                .trim()
                .ifBlank { rawText.replace(Regex("(?i)youtube|ইউটিউব|यूट्यूब"), "").trim() }
            if (query.isNotBlank()) {
                val ytIntent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://www.youtube.com/results?search_query=${android.net.Uri.encode(query)}")).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                try {
                    context.startActivity(ytIntent)
                    val reply = when (languageCode) {
                        "bn" -> "${babe}ইউটিউবে '$query' সার্চ করে খুলে দিয়েছি!"
                        "en" -> "${babe}Searching YouTube for $query now!"
                        else -> "${babe}यूट्यूब पर '$query' सर्च करके खोल दिया है!"
                    }
                    return DeviceCommandResult(handled = true, replyText = reply, launchedAppName = "YouTube")
                } catch (_: Exception) {
                }
            }
        }

        // 9. Chrome / Google / Website Search Voice Command ("chrome mein <query> search karo" / "search <query>")
        val wantsWebSearch = listOf(
            "search ", "google ", "chrome mein ", "chrome me ", "chrome pe ",
            "सर्च करो", "गूगल ", "क्रोम ", "সার্চ করো", "গুগল ", "ক্রোম "
        ).any { it in text }
        if (wantsWebSearch && !text.contains("open chrome") && !text.contains("chrome kholo")) {
            val query = rawText
                .replace(Regex("(?i)(chrome mein|chrome me|chrome pe|google pe|google par|search karo|search|सर्च करो|गूगल पर|क्रोम में|সার্চ করো|গুগলে|ক্রোমে)"), "")
                .trim()
            if (query.length >= 2) {
                val targetUrl = if (query.contains(".") && !query.contains(" ")) {
                    if (query.startsWith("http")) query else "https://$query"
                } else {
                    "https://www.google.com/search?q=${android.net.Uri.encode(query)}"
                }
                val webIntent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(targetUrl)).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                try {
                    context.startActivity(webIntent)
                    val reply = when (languageCode) {
                        "bn" -> "${babe}ক্রোমে '$query' সার্চ করে দিয়েছি!"
                        "en" -> "${babe}Searching Chrome for $query now!"
                        else -> "${babe}क्रोम पर '$query' सर्च कर दिया है!"
                    }
                    return DeviceCommandResult(handled = true, replyText = reply, launchedAppName = "Chrome")
                } catch (_: Exception) {
                }
            }
        }

        // 10. WhatsApp / SMS Messaging Voice Command ("whatsapp message <text>" / "message bhejo <text>")
        val wantsMessage = listOf(
            "whatsapp message", "send message", "message bhejo", "msg bhejo",
            "मैसेज भेजो", "व्हाट्सएप मैसेज", "মেসেজ পাঠাও", "হোয়াটসঅ্যাপ মেসেজ"
        ).any { it in text }
        if (wantsMessage) {
            val msgBody = rawText
                .replace(Regex("(?i)(whatsapp message|send message|message bhejo|msg bhejo|मैसेज भेजो|व्हाट्सएप मैसेज|মেসেজ পাঠাও|হোয়াটসঅ্যাপ মেসেজ)"), "")
                .trim()
                .ifBlank { "Hi!" }
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, msgBody)
                if ("whatsapp" in text || "व्हाट्सएप" in text || "হোয়াটসঅ্যাপ" in text) {
                    setPackage("com.whatsapp")
                }
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            return try {
                context.startActivity(sendIntent)
                val reply = when (languageCode) {
                    "bn" -> "${babe}মেসেজ '$msgBody' পাঠানোর জন্য খুলে দিয়েছি!"
                    "en" -> "${babe}Opening your message '$msgBody' to send now!"
                    else -> "${babe}मैसेज '$msgBody' भेजने के लिए खोल दिया है!"
                }
                DeviceCommandResult(handled = true, replyText = reply)
            } catch (_: Exception) {
                // Fallback to universal share chooser if WhatsApp isn't installed
                val chooser = Intent.createChooser(
                    Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, msgBody)
                    },
                    "Send Message"
                ).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
                runCatching { context.startActivity(chooser) }
                DeviceCommandResult(handled = true, replyText = "${babe}Message ready: $msgBody")
            }
        }

        // 11. Open Any Installed App
        val wantsOpenApp = listOf("open ", "kholo", "खोलो", "चलाओ", "খোলো", "ওপেন", "launch ").any { it in text }
        if (wantsOpenApp) {
            val opened = launchInstalledAppByName(context, text)
            if (opened != null) {
                val reply = when (languageCode) {
                    "bn" -> "${babe}${opened.label} খুলে দিয়েছি!"
                    "en" -> "${babe}Opening ${opened.label} for you!"
                    else -> "${babe}मैंने ${opened.label} खोल दिया है!"
                }
                return DeviceCommandResult(handled = true, replyText = reply, launchedAppName = opened.label)
            }
        }

        // 12. Voice Call / Dialer command (Play-compliant zero-permission ACTION_DIAL)
        val wantsCall = listOf(
            "call ", "dial ", "phone karo", "call karo", "कॉल करो", "फ़ोन लगाओ", "फोन लगाओ",
            "কল দাও", "ফোন দাও", "কল করো", "ফোন করো"
        ).any { it in text }
        if (wantsCall) {
            val digits = rawText.filter { it.isDigit() || it == '+' }
            val dialIntent = if (digits.length >= 3) {
                Intent(Intent.ACTION_DIAL, android.net.Uri.parse("tel:$digits"))
            } else {
                Intent(Intent.ACTION_DIAL)
            }.apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            return try {
                context.startActivity(dialIntent)
                val reply = when (languageCode) {
                    "bn" -> if (digits.length >= 3) "${babe}$digits নম্বরে কল করার জন্য ডায়ালার খুলে দিয়েছি!" else "${babe}কল করার জন্য ডায়ালার খুলে দিয়েছি!"
                    "en" -> if (digits.length >= 3) "${babe}Opening the dialer for $digits now!" else "${babe}Opening the phone dialer for you!"
                    else -> if (digits.length >= 3) "${babe}$digits पर कॉल करने के लिए डायलर खोल दिया है!" else "${babe}कॉल करने के लिए फ़ोन डायलर खोल दिया है!"
                }
                DeviceCommandResult(handled = true, replyText = reply)
            } catch (_: Exception) {
                DeviceCommandResult(handled = false)
            }
        }

        return DeviceCommandResult(handled = false)
    }
}
