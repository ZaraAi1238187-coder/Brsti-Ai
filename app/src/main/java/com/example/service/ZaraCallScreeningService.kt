package com.example.service

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService
import androidx.annotation.RequiresApi
import com.example.data.HindiVoiceController
import com.example.data.ZaraPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Play-Policy Compliant Official Android CallScreeningService (ROLE_CALL_SCREENING):
 * Screens incoming calls BEFORE the phone rings:
 * - Checks user's VIP / Important Numbers list configured in Settings.
 * - Allows important / VIP calls to ring immediately and announces the incoming caller via Zara.
 * - Optionally silences & declines unknown/non-VIP calls automatically when Auto-Filter is ON.
 * Uses zero restricted call-log permissions (100% Google Play Developer Policy compliant).
 */
@RequiresApi(Build.VERSION_CODES.Q)
class ZaraCallScreeningService : CallScreeningService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var voiceController: HindiVoiceController? = null
    private var preferences: ZaraPreferences? = null

    override fun onCreate() {
        super.onCreate()
        preferences = ZaraPreferences(applicationContext)
        voiceController = HindiVoiceController(applicationContext)
    }

    override fun onScreenCall(callDetails: Call.Details) {
        if (callDetails.callDirection != Call.Details.DIRECTION_INCOMING) {
            respondToCall(callDetails, CallResponse.Builder().build())
            return
        }

        val incomingRawNumber = callDetails.handle?.schemeSpecificPart.orEmpty().trim()
        val incomingDigits = incomingRawNumber.filter { it.isDigit() }
        val displayName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            callDetails.callerDisplayName?.trim().orEmpty()
        } else {
            ""
        }

        serviceScope.launch {
            val prefs = preferences
            val enabled = prefs?.callScreeningEnabledFlow?.first() ?: true
            val blockUnknown = prefs?.callScreeningBlockUnknownFlow?.first() ?: false
            val vipRaw = prefs?.callScreeningVipNumbersFlow?.first().orEmpty()
            val lang = prefs?.appLanguageFlow?.first()?.lowercase(Locale.ROOT) ?: "bn"
            val voicePreset = prefs?.voicePresetFlow?.first() ?: "nanachan"
            val voiceOn = prefs?.voiceFeatureActiveFlow?.first() ?: true
            val gfMode = prefs?.girlfriendModeFlow?.first() ?: false
            val elevenKey = prefs?.elevenLabsApiKeyFlow?.first().orEmpty()
            val geminiKey = prefs?.userGeminiApiKeyFlow?.first().orEmpty()

            if (!enabled) {
                respondToCall(callDetails, CallResponse.Builder().build())
                return@launch
            }

            val vipTokens = vipRaw
                .split(",", "\n", ";")
                .map { it.trim() }
                .filter { it.isNotBlank() }

            val isVip = vipTokens.any { token ->
                val tokenDigits = token.filter { it.isDigit() }
                val numberMatch = tokenDigits.length >= 6 && incomingDigits.endsWith(tokenDigits.takeLast(10))
                val nameMatch = displayName.isNotBlank() && displayName.contains(token, ignoreCase = true)
                numberMatch || nameMatch
            }

            val shouldBlock = blockUnknown && vipTokens.isNotEmpty() && !isVip

            val response = if (shouldBlock) {
                CallResponse.Builder()
                    .setDisallowCall(true)
                    .setRejectCall(true)
                    .setSilenceCall(true)
                    .setSkipCallLog(false)
                    .setSkipNotification(false)
                    .build()
            } else {
                CallResponse.Builder()
                    .setDisallowCall(false)
                    .setRejectCall(false)
                    .build()
            }

            respondToCall(callDetails, response)

            if (voiceOn) {
                voiceController?.configureGeminiApiKey(geminiKey)
                voiceController?.configureElevenLabs(elevenKey, "")
                voiceController?.applyVoicePreset(voicePreset)
                voiceController?.setLanguage(lang)
                voiceController?.setGirlfriendMode(gfMode)
                val callerLabel = when {
                    displayName.isNotBlank() -> displayName
                    incomingRawNumber.isNotBlank() -> incomingRawNumber
                    else -> if (lang == "bn") "একটি অজানা নম্বর" else if (lang == "en") "an unknown caller" else "एक अनजान नंबर"
                }

                val spokenAlert = if (shouldBlock) {
                    when (lang) {
                        "bn" -> "শোনো না, $callerLabel থেকে অচেনা কল এসেছিল, আমি মিষ্টি করে কেটে দিয়েছি।"
                        "en" -> "Hey, I screened and gently declined an unknown call from $callerLabel."
                        "hinglish" -> "Suno na, $callerLabel se anjaan call aayi thi, maine reject kar di hai."
                        else -> "सुनो ना, $callerLabel से अनजान कॉल आई थी, मैंने उसे काट दिया है।"
                    }
                } else if (isVip) {
                    when (lang) {
                        "bn" -> "শোনো না! জরুরি কল আসছে, $callerLabel তোমাকে ফোন করছে, কলটা ধরে নাও।"
                        "en" -> "Hey! Important VIP call from $callerLabel, please pick up!"
                        "hinglish" -> "Suno na! Zaroori VIP call aa rahi hai $callerLabel ki, jaldi utha lo."
                        else -> "सुनो ना! ज़रूरी कॉल आ रही है, $callerLabel तुम्हें फ़ोन कर रहे हैं, जल्दी उठा लो।"
                    }
                } else {
                    when (lang) {
                        "bn" -> "শোনো না, $callerLabel থেকে কল আসছে, তুমি চাইলে ধরতে পারো।"
                        "en" -> "Hey, you have an incoming call from $callerLabel."
                        "hinglish" -> "Suno na, $callerLabel se call aa rahi hai."
                        else -> "सुनो ना, $callerLabel से प्यारा सा कॉल आ रहा है, चाहो तो उठा लो।"
                    }
                }
                voiceController?.speakHindi(spokenAlert)
            }
        }
    }

    override fun onDestroy() {
        voiceController?.release()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        fun isCallScreeningRoleHeld(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
            return try {
                val roleManager = context.getSystemService(Context.ROLE_SERVICE) as? RoleManager
                roleManager?.isRoleHeld(RoleManager.ROLE_CALL_SCREENING) == true
            } catch (_: Exception) {
                false
            }
        }

        fun createRequestRoleIntent(context: Context): Intent? {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
            return try {
                val roleManager = context.getSystemService(Context.ROLE_SERVICE) as? RoleManager
                if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) {
                    roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
                } else null
            } catch (_: Exception) {
                null
            }
        }
    }
}
