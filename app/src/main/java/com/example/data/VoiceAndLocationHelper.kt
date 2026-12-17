package com.example.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Geocoder
import android.media.AudioAttributes
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.util.Locale
import java.util.UUID

private const val VOICE_TAG = "ZaraVoice"

data class ZaraVoicePreset(
    val key: String,
    val displayName: String,
    val subtitle: String,
    val elevenLabsSearchName: String,
    val ttsPitch: Float,
    val ttsRate: Float
)

val ZARA_VOICE_PRESETS: List<ZaraVoicePreset> = listOf(
    ZaraVoicePreset(
        key = "nanachan",
        displayName = "Brsti Velvet - Cute Romantic",
        subtitle = "Soft, silky, melodic real female voice (Default)",
        elevenLabsSearchName = "nanachan",
        ttsPitch = 1.12f,
        ttsRate = 0.90f
    ),
    ZaraVoicePreset(
        key = "aanya",
        displayName = "Aanya (Aria) - Sweet & Soft",
        subtitle = "Warm gentle breathy cute girl voice",
        elevenLabsSearchName = "aria",
        ttsPitch = 1.07f,
        ttsRate = 0.87f
    ),
    ZaraVoicePreset(
        key = "meera",
        displayName = "Meera (Bella) - Playful Cute",
        subtitle = "Light, sweet & cheerful young female tone",
        elevenLabsSearchName = "bella",
        ttsPitch = 1.20f,
        ttsRate = 0.96f
    ),
    ZaraVoicePreset(
        key = "kavya",
        displayName = "Kavya (Charlotte) - Calm & Caring",
        subtitle = "Soothing soft romantic companion female voice",
        elevenLabsSearchName = "charlotte",
        ttsPitch = 1.04f,
        ttsRate = 0.85f
    ),
    ZaraVoicePreset(
        key = "riya",
        displayName = "Riya (Jessica) - Expressive Bestie",
        subtitle = "Crystal-clear bright & sweet female voice",
        elevenLabsSearchName = "jessica",
        ttsPitch = 1.16f,
        ttsRate = 0.94f
    ),
    ZaraVoicePreset(
        key = "priya",
        displayName = "Priya (Rachel) - Poised & Sweet",
        subtitle = "Graceful, well-articulated warm female voice",
        elevenLabsSearchName = "rachel",
        ttsPitch = 1.09f,
        ttsRate = 0.91f
    ),
    ZaraVoicePreset(
        key = "ananya",
        displayName = "Ananya (Lily) - Dreamy Romantic",
        subtitle = "Tender, poetic & affectionate female voice",
        elevenLabsSearchName = "lily",
        ttsPitch = 1.14f,
        ttsRate = 0.88f
    ),
    ZaraVoicePreset(
        key = "diya",
        displayName = "Diya (Alice) - Cute Bubbly",
        subtitle = "Friendly, cute & lively young female voice",
        elevenLabsSearchName = "alice",
        ttsPitch = 1.23f,
        ttsRate = 0.98f
    )
)

fun resolveVoicePreset(key: String): ZaraVoicePreset {
    if (key.startsWith("el:")) {
        val parts = key.split("|")
        val voiceId = parts.firstOrNull()?.removePrefix("el:").orEmpty()
        val label = parts.getOrNull(1)?.ifBlank { "ElevenLabs Female Voice" } ?: "ElevenLabs Female Voice"
        val slot = kotlin.math.abs(label.hashCode()) % 5
        val pitch = listOf(1.12f, 1.15f, 1.09f, 1.17f, 1.13f)[slot]
        val rate = listOf(0.90f, 0.93f, 0.87f, 0.94f, 0.89f)[slot]
        return ZaraVoicePreset(
            key = key,
            displayName = label,
            subtitle = "Real Cute Female Voice",
            elevenLabsSearchName = "el:$voiceId",
            ttsPitch = pitch,
            ttsRate = rate
        )
    }
    return ZARA_VOICE_PRESETS.firstOrNull { it.key == key } ?: ZARA_VOICE_PRESETS.first()
}

/**
 * Live audio-to-lip-sync bus connecting TTS utterance word-range events & ElevenLabs playback
 * directly to Zara's 60fps 2.5D animated jaw & mouth rig.
 */
object ZaraLiveVoiceSync {
    private val _isSpeakingLive = MutableStateFlow(false)
    val isSpeakingLive: StateFlow<Boolean> = _isSpeakingLive.asStateFlow()

    private val _visemeOpen = MutableStateFlow(0f)
    val visemeOpen: StateFlow<Float> = _visemeOpen.asStateFlow()

    private val _visemeRound = MutableStateFlow(0.25f)
    val visemeRound: StateFlow<Float> = _visemeRound.asStateFlow()

    private val _pulseTick = MutableStateFlow(0L)
    val pulseTick: StateFlow<Long> = _pulseTick.asStateFlow()

    private val _wakeEventTick = MutableStateFlow(0L)
    val wakeEventTick: StateFlow<Long> = _wakeEventTick.asStateFlow()

    fun notifyWakeWordCalled() {
        _wakeEventTick.value = System.currentTimeMillis()
    }

    fun setSpeaking(active: Boolean) {
        _isSpeakingLive.value = active
        if (!active) {
            _visemeOpen.value = 0f
            _visemeRound.value = 0.2f
        }
    }

    fun onSpokenWordSlice(slice: String) {
        if (slice.isBlank()) return
        val lower = slice.lowercase(Locale.ROOT)
        var openScore = 0.62f
        var roundScore = 0.25f
        for (ch in lower) {
            when (ch) {
                'a', 'आ', 'ा', 'আ', 'া' -> {
                    openScore = maxOf(openScore, 0.92f)
                    roundScore = minOf(roundScore, 0.22f)
                }
                'o', 'u', 'ओ', 'औ', 'उ', 'ऊ', 'ो', 'ौ', 'ु', 'ू', 'ও', 'উ', 'ঊ', 'ো', 'ু', 'ূ' -> {
                    openScore = maxOf(openScore, 0.72f)
                    roundScore = maxOf(roundScore, 0.85f)
                }
                'e', 'i', 'इ', 'ई', 'ए', 'ऐ', 'ि', 'ी', 'े', 'ै', 'ই', 'ঈ', 'এ', 'ি', 'ী', 'ে' -> {
                    openScore = maxOf(openScore, 0.56f)
                    roundScore = minOf(roundScore, 0.12f)
                }
            }
        }
        _visemeOpen.value = openScore
        _visemeRound.value = roundScore
        _pulseTick.value = System.currentTimeMillis()
    }
    fun onAudioAmplitude(openNorm: Float, roundNorm: Float = 0.30f) {
        _visemeOpen.value = openNorm.coerceIn(0f, 1f)
        _visemeRound.value = roundNorm.coerceIn(0.1f, 0.9f)
        _pulseTick.value = System.currentTimeMillis()
    }
}

class HindiVoiceController(context: Context) {
    private val appContext = context.applicationContext
    private val appPrefs by lazy { ZaraPreferences(appContext) }
    private val voiceScope = kotlinx.coroutines.CoroutineScope(
        kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Main.immediate
    )
    private val elevenLabsClient = ElevenLabsVoiceClient(appContext)
    private val geminiVoiceClient = GeminiNeuralVoiceClient(appContext)
    private var speakJob: kotlinx.coroutines.Job? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingUtterance: String? = null
    @Volatile
    private var currentUtteranceText: String = ""
    private var activePreset: ZaraVoicePreset = ZARA_VOICE_PRESETS.first()

    private var activeLanguageCode: String = "bn"
    private var girlfriendModeEnabled: Boolean = false
    @Volatile
    private var userGeminiApiKey: String = ""
    private var selectedLocalVoice: Voice? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    fun configureGeminiApiKey(apiKey: String) {
        userGeminiApiKey = apiKey.trim()
    }

    fun configureElevenLabs(apiKey: String, voiceId: String = "") {
        elevenLabsClient.runtimeApiKey = apiKey.trim()
        elevenLabsClient.runtimeVoiceId = voiceId.trim()
    }

    fun applyVoicePreset(presetKey: String) {
        val preset = resolveVoicePreset(presetKey)
        activePreset = preset
        elevenLabsClient.preferredVoiceKeyword = preset.elevenLabsSearchName
        if (ttsReady) {
            selectCuteFemaleVoiceForLanguage(tts, activeLanguageCode)
        }
        tts?.setPitch(preset.ttsPitch)
        tts?.setSpeechRate(preset.ttsRate)
    }

    fun setLanguage(langCode: String) {
        activeLanguageCode = langCode.lowercase(Locale.ROOT)
        if (ttsReady) {
            applyTtsLanguageLocale(tts, activeLanguageCode)
        }
    }

    fun setGirlfriendMode(enabled: Boolean) {
        girlfriendModeEnabled = enabled
    }

    fun isElevenLabsActive(): Boolean = elevenLabsClient.isConfigured()

    suspend fun fetchElevenLabsFemaleVoices(): List<ElevenLabsFemaleVoice> {
        return elevenLabsClient.fetchRealFemaleVoices()
    }

    private var ttsEngineFallbackTried = false

    private val ttsInitListener: TextToSpeech.OnInitListener = TextToSpeech.OnInitListener { status ->
        if (status == TextToSpeech.SUCCESS) {
            try {
                tts?.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
            } catch (_: Exception) {
            }
            applyTtsLanguageLocale(tts, activeLanguageCode)
            tts?.setSpeechRate(activePreset.ttsRate)
            tts?.setPitch(activePreset.ttsPitch)
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                    ZaraLiveVoiceSync.setSpeaking(true)
                }

                override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                    val txt = currentUtteranceText
                    if (txt.isNotEmpty() && start in txt.indices) {
                        val safeEnd = end.coerceIn(start + 1, txt.length)
                        ZaraLiveVoiceSync.onSpokenWordSlice(txt.substring(start, safeEnd))
                    }
                }

                override fun onDone(utteranceId: String?) {
                    _isSpeaking.value = false
                    ZaraLiveVoiceSync.setSpeaking(false)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _isSpeaking.value = false
                    ZaraLiveVoiceSync.setSpeaking(false)
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    _isSpeaking.value = false
                    ZaraLiveVoiceSync.setSpeaking(false)
                }
            })
            ttsReady = true
            val queued = pendingUtterance
            pendingUtterance = null
            if (!queued.isNullOrBlank()) {
                speakViaAndroidTts(queued)
            }
        } else if (!ttsEngineFallbackTried) {
            // Google TTS not installed on this device -> fall back cleanly to system default TTS
            ttsEngineFallbackTried = true
            try {
                tts?.shutdown()
            } catch (_: Exception) {
            }
            tts = TextToSpeech(appContext, ttsInitListener)
        } else {
            Log.e(VOICE_TAG, "Android TextToSpeech init failed with status=$status")
        }
    }

    init {
        // Prefer Google TTS engine so confirmed sweet Bengali/Hindi/English female voices (bnf/hia/hic/ena/enc)
        // are always used instead of OEM male default engines (Samsung/Xiaomi/Vivo default TTS)
        tts = try {
            TextToSpeech(appContext, ttsInitListener, "com.google.android.tts")
        } catch (_: Exception) {
            ttsEngineFallbackTried = true
            TextToSpeech(appContext, ttsInitListener)
        }
    }

    private fun applyTtsLanguageLocale(engine: TextToSpeech?, langCode: String) {
        val targetLang = when (langCode) {
            "bn" -> "bn"
            "en" -> "en"
            else -> "hi"
        }
        val targetLocale = Locale.Builder().setLanguage(targetLang).setRegion("IN").build()
        var result = engine?.setLanguage(targetLocale)
        if (targetLang == "bn" && (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED)) {
            result = engine?.setLanguage(Locale.Builder().setLanguage("bn").setRegion("BD").build())
        }
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            Log.w(VOICE_TAG, "TTS pack for $targetLang missing; selecting strictly confirmed female fallback")
            val hiFallback = engine?.setLanguage(Locale.Builder().setLanguage("hi").setRegion("IN").build())
            if (hiFallback == TextToSpeech.LANG_MISSING_DATA || hiFallback == TextToSpeech.LANG_NOT_SUPPORTED) {
                engine?.setLanguage(Locale.Builder().setLanguage("en").setRegion("IN").build())
                selectCuteFemaleVoiceForLanguage(engine, "en")
            } else {
                selectCuteFemaleVoiceForLanguage(engine, "hi")
            }
        } else {
            selectCuteFemaleVoiceForLanguage(engine, targetLang)
        }
    }

    private var selectedVoiceIsConfirmedFemale: Boolean = false

    private fun isVoiceInstalledAndUsable(voice: Voice, onlineNow: Boolean): Boolean {
        val feats = try {
            voice.features.orEmpty()
        } catch (_: Exception) {
            emptySet()
        }
        val notInstalled = feats.any { f ->
            f.equals(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED, ignoreCase = true) ||
                "notinstalled" in f.lowercase(Locale.ROOT)
        }
        if (notInstalled) return false
        val nameLower = voice.name.lowercase(Locale.ROOT)
        if (!onlineNow && (voice.isNetworkConnectionRequired || "network" in nameLower)) {
            return false
        }
        return true
    }

    private fun isVoiceMale(voice: Voice): Boolean {
        if (isStrictlyMaleVoiceName(voice.name)) return true
        val feats = try {
            voice.features.orEmpty()
        } catch (_: Exception) {
            emptySet()
        }
        return feats.any { f ->
            val fl = f.lowercase(Locale.ROOT)
            "male" in fl && "female" !in fl
        }
    }

    private fun isKnownFemaleVoice(voice: Voice): Boolean {
        if (isVoiceMale(voice)) return false
        if (isKnownFemaleVoiceName(voice.name)) return true
        val feats = try {
            voice.features.orEmpty()
        } catch (_: Exception) {
            emptySet()
        }
        return feats.any { f ->
            val fl = f.lowercase(Locale.ROOT)
            "female" in fl
        }
    }

    private fun isStrictlyMaleVoiceName(rawName: String): Boolean {
        val name = rawName.lowercase(Locale.ROOT)
        // Always reject explicit male tags FIRST even if another substring looks like "female"
        if ("#male" in name || "_male" in name || "-male" in name || ".male" in name) return true

        val maleSubstringTokens = listOf(
            // Hindi male IDs (Google / OEM) — hi-in-x-cfn is confirmed #male_3, -sfg is #male_2!
            "-hib", "_hib", "hib-", "hib_",
            "-hid", "_hid", "hid-", "hid_",
            "-hie", "_hie", "hie-", "hie_",
            "-hif", "_hif", "hif-",
            "-hii", "_hii", "hii-",
            "-cfn", "_cfn", "cfn-", "cfn_",
            "-sfg", "_sfg", "sfg-", "sfg_",
            "x-hin", "-hin-", "_hin_",
            // Bengali male IDs (Google / OEM) — strictly block -bin (Google bn-in-x-bin is MALE!), -bnm, -bfm, -bnb, -bnd, -bne, -bnh, -ban!
            "-bin", "_bin", "bin-", "bin_",
            "-bnm", "_bnm", "bnm-", "bnm_",
            "-bfm", "_bfm", "bfm-", "bfm_",
            "-bnb", "_bnb", "bnb-",
            "-bnd", "_bnd", "bnd-",
            "-bne", "_bne", "bne-",
            "-bnh", "_bnh", "bnh-",
            "-ban", "_ban", "ban-", "ban_",
            "standard-b", "standard-d", "wavenet-b", "wavenet-d",
            // English & generic Google/OEM male IDs
            "-end", "_end", "end-",
            "-ene", "_ene", "ene-",
            "-eng", "_eng",
            "-gbb", "-gbd", "-rjs",
            "-iom", "-iol", "-tpd", "-tpe", "-sfd",
            "-aub", "-aud", "-esu", "-esd",
            // Samsung / generic male slot codes
            "_m_", "-m-", "_m0", "-m0", "m00", "m01", "m02", "m03", "m04",
            // Named male voices (Google / Microsoft / ElevenLabs / Gemini)
            "madhur", "prabhat", "hemant", "bashkar", "pradeep", "tanveer", "sagar",
            "andrew", "steffan", "christopher", "masculine"
        )
        if (maleSubstringTokens.any { token -> token in name }) return true

        val parts = name.split(Regex("[^a-z0-9]+")).filter { it.isNotBlank() }
        val maleWordTokens = setOf(
            "ravi", "david", "mark", "george", "james", "arthur", "daniel", "guy", "boy", "man",
            "male", "adam", "josh", "sam", "liam", "bill", "brian", "chris", "eric",
            "roger", "will", "puck", "charon", "fenrir", "orus",
            "achird", "algenib", "algieba", "alnilam", "enceladus", "iapetus",
            "pulcherrima", "rasalgethi", "sadachbia", "sadaltager", "schedar",
            "umbriel", "zubenelgenubi"
        )
        if (parts.any { it in maleWordTokens }) return true
        if ("female" in name || "woman" in name || "girl" in name) return false
        return false
    }

    private fun isKnownFemaleVoiceName(rawName: String): Boolean {
        val name = rawName.lowercase(Locale.ROOT)
        if (isStrictlyMaleVoiceName(name)) return false
        // STRICT POSITIVELY-VERIFIED SWEET FEMALE VOICES ONLY (Bengali, Hindi & English):
        val femaleVoiceTokens = listOf(
            // Bengali verified female IDs (Google TTS bn-IN / bn-BD + Microsoft)
            "-bnf", "_bnf", "bnf-", "bnf_",
            "-bfn", "_bfn", "bfn-", "bfn_",
            "-bna", "_bna", "bna-",
            "-bnc", "_bnc", "bnc-",
            // Hindi verified female IDs (hi-in-x-hia, hi-in-x-hic)
            "-hia", "_hia", "hia-",
            "-hic", "_hic", "hic-",
            // English verified female IDs
            "-ena", "_ena", "ena-",
            "-enc", "_enc", "enc-",
            "-iob", "-iog", "-tpc", "-gba", "-gbc", "-fis",
            "-ahp", "-cxx", "-tpf", "-sfb", "-sfc", "-tpa", "-tpb",
            "-aue", "-auf", "-aua", "-auc",
            // Samsung / generic female slot codes
            "f00", "f01", "f02", "f03", "f04",
            // Named female voices
            "swara", "neerja", "tanisha", "nabanita", "prapti", "heera", "kalpana",
            "aria", "jenny", "sonia", "libby", "natasha", "clara",
            "female", "woman", "girl"
        )
        return femaleVoiceTokens.any { token -> token in name }
    }

    private fun selectCuteFemaleVoiceForLanguage(engine: TextToSpeech?, langPrefix: String) {
        val allVoices = try {
            engine?.voices?.toList().orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
        if (allVoices.isEmpty()) {
            selectedVoiceIsConfirmedFemale = false
            selectedLocalVoice = null
            return
        }

        val onlineNow = ZaraOfflineBrain.isInternetAvailable(appContext)
        // Filter out any voice marked notInstalled or requiring network when offline!
        val usableVoices = allVoices.filter { isVoiceInstalledAndUsable(it, onlineNow) }
            .ifEmpty { allVoices.filter { !it.isNetworkConnectionRequired }.ifEmpty { allVoices } }

        // STEP 1 (HIGHEST PRIORITY): Positively-confirmed installed FEMALE voices in the target language
        val confirmedTargetLangFemales = usableVoices.filter { v ->
            v.locale?.language.equals(langPrefix, ignoreCase = true) && isKnownFemaleVoice(v)
        }

        // STEP 2: Positively-confirmed installed FEMALE voices in Bengali / Hindi / English (NEVER male!)
        val confirmedIndianFemales = if (confirmedTargetLangFemales.isNotEmpty()) {
            confirmedTargetLangFemales
        } else {
            usableVoices.filter { v ->
                isKnownFemaleVoice(v) &&
                    (v.locale?.language.equals("bn", ignoreCase = true) ||
                        v.locale?.language.equals("hi", ignoreCase = true) ||
                        v.locale?.language.equals("en", ignoreCase = true))
            }
        }

        // STEP 3: Any positively-confirmed installed FEMALE voice on the device
        val confirmedAnyFemales = if (confirmedIndianFemales.isNotEmpty()) {
            confirmedIndianFemales
        } else {
            usableVoices.filter { v -> isKnownFemaleVoice(v) }
        }

        // STEP 4: Extreme fallback ONLY if phone has zero known Google/named female IDs -> never male, never generic -language
        val verifiedPool = if (confirmedAnyFemales.isNotEmpty()) {
            confirmedAnyFemales
        } else {
            usableVoices.filter { v ->
                !isVoiceMale(v) && !v.name.endsWith("-language", ignoreCase = true)
            }.ifEmpty {
                usableVoices.filter { !isVoiceMale(it) }
            }
        }

        val rankedFemaleVoices = verifiedPool.sortedByDescending { voice ->
            val name = voice.name.lowercase(Locale.ROOT)
            var score = voice.quality
            if (onlineNow && "network" in name) score += 700
            if (!onlineNow && !voice.isNetworkConnectionRequired) score += 2500
            if (voice.quality >= Voice.QUALITY_HIGH) score += 450
            if ("-bnf" in name || "-bna" in name || "-hia" in name || "-ena" in name) score += 2600
            if ("-bfn" in name || "-bnc" in name || "-hic" in name || "-enc" in name || "-ahp" in name || "-cxx" in name) score += 2200
            if (isKnownFemaleVoiceName(name)) score += 2000
            if ("female" in name || "woman" in name) score += 1200
            if (voice.locale?.language.equals(langPrefix, ignoreCase = true)) score += 900
            if (voice.locale?.country.equals("IN", ignoreCase = true)) score += 400
            score
        }

        // Cycle ONLY among positively-confirmed female voices so different presets/devices sound distinct!
        val presetSlot = when (activePreset.key) {
            "nanachan" -> 0
            "aanya" -> 1
            "meera" -> 0
            "kavya" -> 1
            "riya" -> 2
            "priya" -> 0
            "ananya" -> 1
            "diya" -> 2
            else -> kotlin.math.abs(activePreset.key.hashCode()) % 3
        }
        val bestVoice = if (rankedFemaleVoices.isNotEmpty()) {
            val safeSize = minOf(rankedFemaleVoices.size, 3)
            rankedFemaleVoices[presetSlot % safeSize]
        } else null
        if (bestVoice != null && !isVoiceMale(bestVoice)) {
            selectedLocalVoice = bestVoice
            selectedVoiceIsConfirmedFemale = isKnownFemaleVoice(bestVoice)
            try {
                // ALWAYS set matching language BEFORE setting voice so Android never silently falls back to male default!
                bestVoice.locale?.let { engine?.language = it }
                engine?.voice = bestVoice
                Log.d(
                    VOICE_TAG,
                    "Locked strictly-female TTS voice [${activePreset.key}] online=$onlineNow: ${bestVoice.name} (${bestVoice.locale}, confirmedFemale=$selectedVoiceIsConfirmedFemale)"
                )
            } catch (_: Exception) {
            }
        } else {
            selectedLocalVoice = null
            selectedVoiceIsConfirmedFemale = false
        }
    }

    private fun sanitizeForSpeech(raw: String): String {
        val stripped = raw
            // Remove URLs so TTS never reads "https colon slash slash..."
            .replace(Regex("https?://\\S+"), " ")
            // Remove bracketed stage directions / metadata
            .replace(Regex("\\[[^\\]]*]"), " ")
            // Remove markdown formatting & bullet symbols
            .replace(Regex("[*#`_~•|<>]"), " ")
            .replace(Regex("(?m)^\\s*[-+]\\s+"), "")
            .replace(Regex("(?m)^\\s*\\d+[.)]\\s+"), "")
            // Strip emojis & pictographs so TTS never pauses awkwardly or reads emoji names aloud
            .replace(Regex("[\\uD83C-\\uDBFF\\uDC00-\\uDFFF]+"), " ")
            .replace(Regex("[\\u2600-\\u27BF\\uFE0F]"), " ")
            // Replace choppy ellipses & line breaks with clean natural pauses
            .replace("…", ", ")
            .replace("...", ", ")
            .replace(Regex("\\n+"), ". ")
            .replace(Regex("\\s*,\\s*,+"), ", ")
            .replace(Regex("\\s*\\.\\s*\\.+"), ". ")
            .replace(Regex("\\s+"), " ")
            .trim()
        return stripped
    }

    fun speakHindi(text: String) {
        if (text.isBlank()) return
        val sanitized = sanitizeForSpeech(text)
        if (sanitized.isEmpty()) return

        stopSpeaking()
        currentUtteranceText = sanitized

        val onlineNow = ZaraOfflineBrain.isInternetAvailable(appContext)
        speakJob = voiceScope.launch {
            val effectiveGeminiKey = userGeminiApiKey.ifBlank {
                runCatching { appPrefs.userGeminiApiKeyFlow.first().trim() }.getOrDefault("")
            }
            if (effectiveGeminiKey.isNotBlank() && userGeminiApiKey.isBlank()) {
                userGeminiApiKey = effectiveGeminiKey
            }
            var played = false
            // Priority 1: Real ElevenLabs Female Voice (when configured & online)
            if (onlineNow && elevenLabsClient.isConfigured()) {
                played = elevenLabsClient.speakWithNanachan(
                    text = sanitized,
                    onStarted = {
                        _isSpeaking.value = true
                        ZaraLiveVoiceSync.setSpeaking(true)
                    },
                    onFinished = {
                        _isSpeaking.value = false
                        ZaraLiveVoiceSync.setSpeaking(false)
                    }
                )
            }
            // Priority 2: Built-in Studio Neural Female Voice (uses personal user Gemini Key first when present, else Firebase AI Logic; plays cached clips OFFLINE!)
            if (!played) {
                played = geminiVoiceClient.speakExpressive(
                    text = sanitized,
                    presetKey = activePreset.key,
                    languageCode = activeLanguageCode,
                    girlfriendMode = girlfriendModeEnabled,
                    userApiKey = effectiveGeminiKey,
                    onStarted = {
                        _isSpeaking.value = true
                        ZaraLiveVoiceSync.setSpeaking(true)
                    },
                    onFinished = {
                        _isSpeaking.value = false
                        ZaraLiveVoiceSync.setSpeaking(false)
                    }
                )
            }
            // Priority 3: Strictly Female On-Device Android TTS (100% OFFLINE & KEYLESS safe, ZERO male voices!)
            if (!played) {
                speakViaAndroidTts(sanitized)
            }
        }
    }

    private fun speakViaAndroidTts(sanitized: String) {
        val smoothedForLocalTts = sanitized
            .replace("...", ", ")
            .replace(Regex("\\s+"), " ")
            .trim()
        currentUtteranceText = smoothedForLocalTts
        if (!ttsReady) {
            pendingUtterance = smoothedForLocalTts
            return
        }
        try {
            val onlineNow = ZaraOfflineBrain.isInternetAvailable(appContext)
            // Always lock strictly confirmed installed female voice before every utterance (works with ZERO Gemini Key & OFFLINE!)
            val activeVoice = selectedLocalVoice ?: tts?.voice
            val needsReselect = activeVoice == null ||
                !isVoiceInstalledAndUsable(activeVoice, onlineNow) ||
                isVoiceMale(activeVoice) ||
                !isKnownFemaleVoice(activeVoice)
            if (needsReselect) {
                selectCuteFemaleVoiceForLanguage(tts, activeLanguageCode)
            } else {
                activeVoice.locale?.let { tts?.language = it }
                tts?.voice = activeVoice
            }

            val currentVoice = selectedLocalVoice ?: tts?.voice
            if (currentVoice == null || isVoiceMale(currentVoice)) {
                Log.w(VOICE_TAG, "Blocked non-female/male TTS voice fallback: ${currentVoice?.name}")
                _isSpeaking.value = false
                ZaraLiveVoiceSync.setSpeaking(false)
                return
            }

            // If offline device has no installed Bengali female voice and we locked an installed
            // Hindi/English female voice instead, phonetically transliterate Bengali/Devanagari so
            // Android speaks fluently in that verified female voice without reverting to male Bengali!
            val spokenPayload = adaptTextToFemaleVoiceLocale(
                text = smoothedForLocalTts,
                voiceLang = currentVoice.locale?.language.orEmpty()
            )

            // Preserve each preset's distinct feminine pitch & speech rate (never flatten all presets together!)
            val basePitch = if (selectedVoiceIsConfirmedFemale) {
                activePreset.ttsPitch.coerceIn(1.06f, 1.28f)
            } else {
                maxOf(activePreset.ttsPitch + 0.18f, 1.32f).coerceAtMost(1.42f)
            }
            val pitch = if (girlfriendModeEnabled) (basePitch + 0.03f).coerceAtMost(1.42f) else basePitch.coerceAtMost(1.40f)
            val rate = if (girlfriendModeEnabled) (activePreset.ttsRate - 0.02f).coerceAtLeast(0.84f) else activePreset.ttsRate
            tts?.setPitch(pitch)
            tts?.setSpeechRate(rate)
            val params = Bundle().apply {
                putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
            }
            val utteranceId = UUID.randomUUID().toString()
            tts?.speak(spokenPayload, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        } catch (e: Exception) {
            Log.w(VOICE_TAG, "TTS speak failed: ${e.message}")
            _isSpeaking.value = false
            ZaraLiveVoiceSync.setSpeaking(false)
        }
    }

    private fun adaptTextToFemaleVoiceLocale(text: String, voiceLang: String): String {
        val target = voiceLang.lowercase(Locale.ROOT)
        val hasBengali = text.any { it in '\u0980'..'\u09FF' }
        val hasDevanagari = text.any { it in '\u0900'..'\u097F' }
        return when {
            target == "hi" && hasBengali -> transliterateBengaliToDevanagari(text)
            target != "bn" && target != "hi" && (hasBengali || hasDevanagari) -> transliterateIndicToRoman(text)
            else -> text
        }
    }

    private fun transliterateBengaliToDevanagari(input: String): String {
        val replaced = input
            .replace("ক্ষ", "क्ष")
            .replace("জ্ঞ", "ग्य")
            .replace("ৎ", "त्")
            .replace("ঁ", "ँ")
            .replace("ং", "ं")
            .replace("ঃ", "ः")
            .replace("অ", "ओ")
            .replace("আ", "आ")
            .replace("ই", "इ")
            .replace("ঈ", "ई")
            .replace("উ", "उ")
            .replace("ঊ", "ऊ")
            .replace("ঋ", "ऋ")
            .replace("এ", "ए")
            .replace("ঐ", "ऐ")
            .replace("ও", "ओ")
            .replace("ঔ", "औ")
            .replace("ক", "क")
            .replace("খ", "ख")
            .replace("গ", "ग")
            .replace("ঘ", "घ")
            .replace("ঙ", "ङ")
            .replace("চ", "च")
            .replace("ছ", "छ")
            .replace("জ", "ज")
            .replace("ঝ", "झ")
            .replace("ঞ", "ञ")
            .replace("ট", "ट")
            .replace("ঠ", "ठ")
            .replace("ড", "ड")
            .replace("ঢ", "ढ")
            .replace("ণ", "ण")
            .replace("ত", "त")
            .replace("থ", "थ")
            .replace("द", "द")
            .replace("দ", "द")
            .replace("ধ", "ध")
            .replace("ন", "न")
            .replace("প", "प")
            .replace("ফ", "फ")
            .replace("ব", "ब")
            .replace("ভ", "भ")
            .replace("ম", "म")
            .replace("য", "ज")
            .replace("য়", "य")
            .replace("য়", "य")
            .replace("র", "र")
            .replace("ল", "ल")
            .replace("শ", "श")
            .replace("ষ", "श")
            .replace("স", "स")
            .replace("হ", "ह")
            .replace("ড়", "ड़")
            .replace("ড়", "ड़")
            .replace("ঢ়", "ढ़")
            .replace("ঢ়", "ढ़")
            .replace("া", "ा")
            .replace("ি", "ि")
            .replace("ী", "ी")
            .replace("ু", "ु")
            .replace("ূ", "ू")
            .replace("ৃ", "ृ")
            .replace("ে", "े")
            .replace("ৈ", "ै")
            .replace("ো", "ो")
            .replace("ৌ", "ौ")
            .replace("্", "्")
            .replace("।", "।")
        return replaced
    }

    private fun transliterateIndicToRoman(input: String): String {
        val normalized = input
            .replace("\u09AF\u09BC", "\u09DF") // য় -> single codepoint য়
            .replace("\u09A1\u09BC", "\u09DC") // ড + nukta -> ড়
            .replace("\u09A2\u09BC", "\u09DD") // ঢ + nukta -> ঢ়
        val sb = StringBuilder(normalized.length * 2)
        for (ch in normalized) {
            val mapped = when (ch) {
                'অ', 'अ' -> "o"
                'আ', 'आ', 'া', 'ा' -> "aa"
                'ই', 'ঈ', 'इ', 'ई', 'ি', 'ী', 'ि', 'ी' -> "i"
                'উ', 'ঊ', 'उ', 'ऊ', 'ু', 'ূ', 'ु', 'ू' -> "u"
                'এ', 'ए', 'ে', 'े' -> "e"
                'ঐ', 'ऐ', 'ৈ', 'ै' -> "oi"
                'ও', 'ओ', 'ো', 'ो' -> "o"
                'ঔ', 'औ', 'ৌ', 'ौ' -> "ou"
                'ক', 'क' -> "k"
                'খ', 'ख' -> "kh"
                'গ', 'ग' -> "g"
                'ঘ', 'घ' -> "gh"
                'চ', 'च' -> "ch"
                'ছ', 'छ' -> "chh"
                'জ', 'য', 'ज' -> "j"
                'ঝ', 'झ' -> "jh"
                'ট', 'ত', 'ट', 'त' -> "t"
                'ঠ', 'থ', 'ठ', 'थ' -> "th"
                'ড', 'দ', 'ड', 'द' -> "d"
                'ঢ', 'ধ', 'ढ', 'ध', 'ঢ়' -> "dh"
                'ণ', 'ন', 'ण', 'न' -> "n"
                'প', 'प' -> "p"
                'ফ', 'फ' -> "ph"
                'ব', 'व', 'ब' -> "b"
                'ভ', 'भ' -> "bh"
                'ম', 'म' -> "m"
                'য়', 'य' -> "y"
                'র', 'र', 'ড়' -> "r"
                'ল', 'ल' -> "l"
                'শ', 'ষ', 'স', 'श', 'ष', 'स' -> "s"
                'হ', 'ह' -> "h"
                'ং', 'ं', 'ঙ', 'ঁ', 'ँ' -> "n"
                'ৎ' -> "t"
                '্', '्', '়' -> ""
                '।' -> ". "
                else -> ch.toString()
            }
            sb.append(mapped)
        }
        return sb.toString()
    }

    fun stopSpeaking() {
        speakJob?.cancel()
        speakJob = null
        elevenLabsClient.stopPlayback()
        geminiVoiceClient.stopPlayback()
        pendingUtterance = null
        currentUtteranceText = ""
        tts?.stop()
        _isSpeaking.value = false
        ZaraLiveVoiceSync.setSpeaking(false)
    }

    fun release() {
        stopSpeaking()
        elevenLabsClient.release()
        geminiVoiceClient.release()
        tts?.shutdown()
        tts = null
        ttsReady = false
        _isSpeaking.value = false
        voiceScope.cancel()
    }
}

class HindiSpeechInputController(context: Context) {
    private val appContext = context.applicationContext
    private var recognizer: SpeechRecognizer? = null

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    fun startListening(
        languageCode: String = "bn",
        onResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            val unavailable = when (languageCode.lowercase(Locale.ROOT)) {
                "bn" -> "এই ডিভাইসে ভয়েস রেকগনিশন উপলব্ধ নেই।"
                "en" -> "Voice recognition is not available on this device."
                else -> "इस डिवाइस पर वॉइस रिकग्निशन उपलब्ध नहीं है।"
            }
            onError(unavailable)
            return
        }
        stopListening()
        val sr = SpeechRecognizer.createSpeechRecognizer(appContext)
        recognizer = sr
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                _isListening.value = true
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                _isListening.value = false
            }

            override fun onError(error: Int) {
                _isListening.value = false
                // In hands-free / offline mode, silence transient timeouts cleanly instead of spamming error banners
                val micBusyMsg = when (languageCode.lowercase(Locale.ROOT)) {
                    "bn" -> "মাইক্রোফোন এখন ব্যস্ত, একটু পরে আবার চেষ্টা করুন।"
                    "en" -> "Microphone is busy, please try again."
                    else -> "माइक्रोफ़ोन व्यस्त है, कृपया पुनः प्रयास करें।"
                }
                val msg = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> ""
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> ""
                    SpeechRecognizer.ERROR_AUDIO -> micBusyMsg
                    else -> ""
                }
                onError(msg)
            }

            override fun onResults(results: Bundle?) {
                _isListening.value = false
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val spoken = matches?.firstOrNull()?.trim()
                if (!spoken.isNullOrEmpty()) {
                    onResult(spoken)
                } else {
                    onError("")
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val localeTag = when (languageCode.lowercase(Locale.ROOT)) {
            "bn" -> "bn-IN"
            "en" -> "en-IN"
            else -> "hi-IN"
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1200L)
            if (!ZaraOfflineBrain.isInternetAvailable(appContext)) {
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }
        }
        sr.startListening(intent)
    }

    fun stopListening() {
        _isListening.value = false
        try {
            recognizer?.stopListening()
            recognizer?.destroy()
        } catch (_: Exception) {
        }
        recognizer = null
    }
}

object DeviceTelemetryHelper {
    @SuppressLint("HardwareIds")
    fun getStableDeviceId(context: Context): String {
        val raw = try {
            android.provider.Settings.Secure.getString(
                context.contentResolver,
                android.provider.Settings.Secure.ANDROID_ID
            ).orEmpty()
        } catch (_: Exception) {
            ""
        }
        val basis = if (raw.isNotBlank()) raw else "${Build.MANUFACTURER}_${Build.MODEL}_${Build.DEVICE}"
        return try {
            val digest = MessageDigest.getInstance("SHA-256").digest(basis.toByteArray(Charsets.UTF_8))
            "DEV-" + digest.take(6).joinToString("") { "%02X".format(it) }
        } catch (_: Exception) {
            "DEV-${basis.hashCode().toUInt().toString(16).uppercase()}"
        }
    }

    fun getDeviceModelName(): String {
        val manufacturer = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        return if (model.lowercase(Locale.ROOT).startsWith(manufacturer.lowercase(Locale.ROOT))) {
            model.replaceFirstChar { it.uppercaseChar() }
        } else {
            "${manufacturer.replaceFirstChar { it.uppercaseChar() }} $model".trim()
        }.ifBlank { "Android Device" }
    }

    fun hasLocationPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchLiveLocationText(context: Context): String {
        if (!hasLocationPermission(context)) {
            return "लोकेशन अनुमति नहीं दी गई"
        }
        return try {
            val client = LocationServices.getFusedLocationProviderClient(context)
            val cts = CancellationTokenSource()
            val location = try {
                client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token).await()
            } catch (_: Exception) {
                null
            } ?: client.lastLocation.await()

            if (location == null) {
                return "लोकेशन उपलब्ध नहीं है"
            }

            val lat = String.format(Locale.US, "%.4f", location.latitude)
            val lon = String.format(Locale.US, "%.4f", location.longitude)
            val placeName = resolveCityName(context, location.latitude, location.longitude)
            if (placeName.isNotBlank()) {
                "$placeName ($lat, $lon)"
            } else {
                "Lat $lat, Lon $lon"
            }
        } catch (e: Exception) {
            Log.w(VOICE_TAG, "Location fetch failed: ${e.message}")
            "लोकेशन उपलब्ध नहीं है"
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun resolveCityName(context: Context, lat: Double, lon: Double): String =
        withContext(Dispatchers.IO) {
            try {
                if (!Geocoder.isPresent()) return@withContext ""
                val geocoder = Geocoder(context, Locale.getDefault())
                val addresses = geocoder.getFromLocation(lat, lon, 1)
                val addr = addresses?.firstOrNull() ?: return@withContext ""
                listOfNotNull(
                    addr.locality ?: addr.subAdminArea,
                    addr.adminArea,
                    addr.countryName
                ).distinct().joinToString(", ")
            } catch (_: Exception) {
                ""
            }
        }
}
