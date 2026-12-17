package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

const val BOOTSTRAPPED_ADMIN_EMAIL = "swapnil.123.8187@gmail.com"
const val DEFAULT_FREE_TRIAL_MINUTES = 10L
const val DEFAULT_PREMIUM_WEBSITE_URL = ""

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val deviceModel: String = "",
    val locationText: String = "",
    val selectedVoice: String = "Nanachan - Alluring",
    val premiumActive: Boolean = false,
    val premiumExpiresAtMillis: Long = 0L, // 0L = lifetime / unlimited when premiumActive == true
    val banned: Boolean = false,
    val trialSecondsUsed: Long = 0L,
    val dailyUsageDate: String = "",
    val activatedCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    @ServerTimestamp val lastActiveAt: Timestamp? = null
) {
    fun isPremiumCurrentlyValid(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (!premiumActive) return false
        return premiumExpiresAtMillis == 0L || premiumExpiresAtMillis > nowMillis
    }
}

/**
 * Auto-registered device account created immediately when a user enters their Gemini API key.
 * Tracks user name, real phone model, live GPS/network location, install session, and Admin ban/Pro status.
 */
@Keep
@IgnoreExtraProperties
data class DeviceSession(
    @DocumentId val id: String = "",
    val deviceId: String = "",
    val installSessionId: String = "",
    val displayName: String = "",
    val phoneModel: String = "",
    val locationText: String = "",
    val selectedVoice: String = "Nanachan - Alluring",
    val hasGeminiKey: Boolean = true,
    val banned: Boolean = false,
    val premiumActive: Boolean = false,
    val premiumExpiresAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    @ServerTimestamp val lastActiveAt: Timestamp? = null
) {
    fun isPremiumCurrentlyValid(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (!premiumActive) return false
        return premiumExpiresAtMillis == 0L || premiumExpiresAtMillis > nowMillis
    }

    fun toUserProfile(): UserProfile = UserProfile(
        id = "dev_${deviceId.ifBlank { id }}",
        userId = "dev_${deviceId.ifBlank { id }}",
        displayName = displayName.ifBlank { phoneModel.ifBlank { "Brsti Device User" } },
        email = "Gemini Key • ${installSessionId.take(8).ifBlank { deviceId.take(8) }}",
        deviceModel = phoneModel.ifBlank { deviceId },
        locationText = locationText,
        selectedVoice = selectedVoice,
        premiumActive = premiumActive,
        premiumExpiresAtMillis = premiumExpiresAtMillis,
        banned = banned,
        trialSecondsUsed = 0L,
        dailyUsageDate = "",
        activatedCode = "",
        createdAt = createdAt,
        updatedAt = updatedAt,
        lastActiveAt = lastActiveAt
    )
}

@Keep
@IgnoreExtraProperties
data class PromoCode(
    @DocumentId val id: String = "",
    val code: String = "",
    val used: Boolean = false,
    val createdByUid: String = "",
    val usedByUid: String = "",
    val usedByEmail: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppConfig(
    @DocumentId val id: String = "main",
    val premiumWebsiteUrl: String = DEFAULT_PREMIUM_WEBSITE_URL,
    val websiteConnected: Boolean = true,
    val freeTrialMinutes: Long = DEFAULT_FREE_TRIAL_MINUTES,
    val announcementHindi: String = "",
    val serverShutdown: Boolean = false,
    val serverShutdownMessage: String = "Brsti Ai সার্ভার এখন মেইনটেন্যান্সের জন্য সাময়িকভাবে বন্ধ আছে। অনুগ্রহ করে কিছুক্ষণ পর আবার চেষ্টা করুন।",
    val limitPopupTitle: String = "Today's free minutes are used up",
    val limitPopupMessage: String = "Aaj ke free minute khatam ho gaye. Kal phir baat karte hain, ya license activate karo to abhi unlimited baat ho sakti hai.",
    val licensePriceText: String = "₹999",
    val plan7DaysPriceText: String = "₹199",
    val plan30DaysPriceText: String = "₹499",
    val licenseDiscountText: String = "",
    val licenseSubtitle: String = "One-time payment. Yours for life.",
    val licensePerksText: String = "Unlimited talk. No daily limit.\nEvery tool Brsti has.\nGames with Brsti, Girlfriend Mode & all voices.",
    val ownerName: String = "Brsti Ai Official",
    val aboutTagline: String = "Tumhari AI saathi, tumhare phone pe",
    val aboutDescription: String = "Brsti tumse baat karti hai, tumhara khayal rakhti hai, kabhi kabhi nakhre dikhati hai — aur tumhara poora phone chalati hai.",
    val telegramUrl: String = "",
    val whatsappUrl: String = "",
    val privacyContactText: String = "Koi sawaal? Brsti Ai support se contact karo.",
    val customGamesJson: String = "[]",
    val activeCodeHashesJson: String = "[]",
    val premiumButtonsJson: String = "{}",
    val cloudElevenLabsApiKey: String = "",
    val cloudElevenLabsVoiceId: String = "",
    val cloudFirebaseWebApiKey: String = "",
    val updatedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isButtonPremiumLocked(buttonKey: String, isAdminOrPremium: Boolean): Boolean {
        if (isAdminOrPremium) return false
        val overrides = parsePremiumButtonLocks(premiumButtonsJson)
        val defaultPremium = ZARA_CONTROLLABLE_BUTTONS.firstOrNull { it.key == buttonKey }?.defaultPremium ?: false
        return overrides[buttonKey] ?: defaultPremium
    }
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val sender: String = "user", // "user" or "zara"
    val content: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class CustomGameEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val url: String
)

fun parseCustomGames(json: String): List<CustomGameEntry> {
    if (json.isBlank()) return emptyList()
    return try {
        val arr = JSONArray(json)
        List(arr.length()) { i ->
            val obj = arr.getJSONObject(i)
            CustomGameEntry(
                id = obj.optString("id", "game_$i"),
                title = obj.optString("title", "Mini Game"),
                subtitle = obj.optString("subtitle", "Play Online"),
                url = obj.optString("url", "")
            )
        }.filter { it.title.isNotBlank() && it.url.startsWith("http") }
    } catch (_: Exception) {
        emptyList()
    }
}

fun serializeCustomGames(games: List<CustomGameEntry>): String {
    val arr = JSONArray()
    games.take(20).forEach { g ->
        arr.put(
            JSONObject()
                .put("id", g.id)
                .put("title", g.title.take(40))
                .put("subtitle", g.subtitle.take(60))
                .put("url", g.url.take(300))
        )
    }
    return arr.toString()
}

/**
 * Deterministic salted SHA-256 hash of a 6-digit promo code so zero-login devices can verify
 * Admin-generated codes against publicConfig/main.activeCodeHashesJson without exposing plaintext codes.
 */
fun hashSixDigitPromoCode(code: String): String {
    val clean = code.filter { it.isDigit() }
    val digest = MessageDigest.getInstance("SHA-256")
        .digest("zara_ai_code_v2:$clean".toByteArray(Charsets.UTF_8))
    return digest.take(12).joinToString("") { "%02x".format(it) }
}

fun parseHashSet(json: String): Set<String> {
    if (json.isBlank()) return emptySet()
    return try {
        val arr = JSONArray(json)
        buildSet {
            for (i in 0 until arr.length()) {
                val v = arr.optString(i, "").trim()
                if (v.isNotEmpty()) add(v)
            }
        }
    } catch (_: Exception) {
        emptySet()
    }
}

fun serializeHashSet(hashes: Collection<String>): String {
    val arr = JSONArray()
    hashes.distinct().take(200).forEach { arr.put(it) }
    return arr.toString()
}

data class ZaraButtonControlDef(
    val key: String,
    val titleBn: String,
    val titleEn: String,
    val defaultPremium: Boolean
)

val ZARA_CONTROLLABLE_BUTTONS: List<ZaraButtonControlDef> = listOf(
    ZaraButtonControlDef("live_video_call", "লাইভ ভিডিও কল ও স্ক্রিন শেয়ার", "Live Video Call & Screen Share", false),
    ZaraButtonControlDef("phone_launcher", "রিয়েল ফোন লঞ্চার ওভারলে", "Real Phone Launcher Overlay", false),
    ZaraButtonControlDef("app_orbit", "গ্যালাক্সি অ্যাপ অরবিট", "Galaxy App Orbit", false),
    ZaraButtonControlDef("game_zone", "বৃষ্টি গেম জোন", "Brsti Game Zone", false),
    ZaraButtonControlDef("scanner_vision", "ক্যামেরা ভিশন ও স্ক্যানার", "Camera Vision & Scanner", false),
    ZaraButtonControlDef("girlfriend_mode", "গার্লফ্রেন্ড ও লাভ মোড", "Girlfriend & Love Mode", false),
    ZaraButtonControlDef("voice_guardian", "ভয়েস গার্ডিয়ান ও রিমাইন্ডার", "Voice Guardian & Alarms", false),
    ZaraButtonControlDef("bg_24x7", "২৪×৭ ব্যাকগ্রাউন্ড ওয়েক-ওয়ার্ড", "24x7 Background Wake-Word", false),
    ZaraButtonControlDef("call_screener", "অটো কল স্ক্রিনার (বৃষ্টি কল ধরবে)", "Auto Call Screener", false),
    ZaraButtonControlDef("extra_voices", "সব কিউট মেয়ে ভয়েস আনলক", "All Cute Female Voices", false),
    ZaraButtonControlDef("yaadein_memory", "মেমোরি ও চ্যাট হিস্ট্রি (ইয়াদেঁ)", "Memory & Chat History", false),
    ZaraButtonControlDef("photo_studio", "ফটো এডিটিং স্টুডিও", "Photo Editing Studio", false),
    ZaraButtonControlDef("video_studio", "লং ভিডিও এডিটিং স্টুডিও", "Long Video Editing Studio", false),
    ZaraButtonControlDef("education_hub", "শিক্ষা ও ডিজিটাল লাইব্রেরি", "Education & Digital Library", false)
)

fun parsePremiumButtonLocks(json: String): Map<String, Boolean> {
    if (json.isBlank() || json == "{}") return emptyMap()
    return try {
        val obj = JSONObject(json)
        buildMap {
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                put(k, obj.optBoolean(k, false))
            }
        }
    } catch (_: Exception) {
        emptyMap()
    }
}

fun serializePremiumButtonLocks(map: Map<String, Boolean>): String {
    val obj = JSONObject()
    map.entries.take(40).forEach { (k, v) ->
        if (k.isNotBlank()) obj.put(k.take(50), v)
    }
    return obj.toString()
}
