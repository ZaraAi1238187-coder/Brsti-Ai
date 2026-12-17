package com.example.data

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

private const val EL_TAG = "ElevenLabsVoice"

/**
 * Represents a real, verified ElevenLabs female voice returned from /v1/voices
 * or matched from the built-in curated female catalog.
 */
data class ElevenLabsFemaleVoice(
    val voiceId: String,
    val name: String,
    val description: String,
    val accent: String = "Multilingual"
)

/**
 * Real ElevenLabs Text-to-Speech client strictly locked to FEMALE voices ONLY.
 * - Filters /v1/voices strictly by female gender & excludes all male voice names/labels.
 * - Supports ALL curated real ElevenLabs female voices (Nanachan, Aria, Bella, Charlotte,
 *   Jessica, Rachel, Sarah, Lily, Alice, Matilda, Elli, Laura, Gigi, Grace, Serena, etc.).
 * - Uses `eleven_multilingual_v2` for silky, natural, expressive Hindi / Bengali / English speech.
 * - Cleanly returns `false` when unconfigured so HindiVoiceController seamlessly uses
 *   built-in Firebase AI Logic Studio Neural Female Voice + strict female Android TTS
 *   with ZERO API keys required.
 */
class ElevenLabsVoiceClient(context: Context) {
    private val appContext = context.applicationContext
    private var mediaPlayer: MediaPlayer? = null
    private val cachedVoiceIdsByKeyword = java.util.concurrent.ConcurrentHashMap<String, String>()

    @Volatile
    private var cachedFemaleCatalog: List<ElevenLabsFemaleVoice> = emptyList()

    @Volatile
    var runtimeApiKey: String = ""

    @Volatile
    var runtimeVoiceId: String = ""

    @Volatile
    var preferredVoiceKeyword: String = "nanachan"

    companion object {
        // Explicit male voice name blocklist (all standard ElevenLabs male voices & common male keywords)
        private val BLOCKED_MALE_NAMES = setOf(
            "adam", "antoni", "arnold", "bill", "brian", "callum", "charlie", "chris",
            "clyde", "daniel", "dave", "drew", "eric", "ethan", "fin", "george",
            "giovanni", "harry", "james", "jeremy", "joseph", "josh", "liam", "marcus",
            "michael", "patrick", "paul", "roger", "sam", "thomas", "will", "alex",
            "john", "david", "mark", "peter", "robert", "richard", "kevin", "jason",
            "ryan", "arjun", "rohit", "raj", "vikram", "amit", "rahul", "kabir", "dev",
            "man", "boy", "guy", "male", "masculine", "baritone", "deep male"
        )

        // Official ElevenLabs verified real female voice IDs (fallback when library lookup is unavailable)
        private val VERIFIED_FEMALE_FALLBACK_IDS: Map<String, String> = mapOf(
            "nanachan" to "EXAVITQu4vr4xnSDxMaL", // Sarah / Soft warm female fallback if Nanachan not in account
            "aria" to "9BWtsMINqrJLrRacOk9x",     // Aria — expressive warm female
            "bella" to "EXAVITQu4vr4xnSDxMaL",    // Sarah/Bella — soft sweet female
            "charlotte" to "XB0fDUnXU5powFXDhCwa",// Charlotte — calm velvety female
            "jessica" to "cgSgspJ2msm6clMCkdW9",  // Jessica — bright expressive female
            "rachel" to "21m00Tcm4TlvDq8ikWAM",   // Rachel — clear poised female
            "lily" to "pFZP5JQG7iQjIQuC4Bku",     // Lily — gentle romantic female
            "alice" to "Xb7hH8MSUJpSbSDYk0k2"     // Alice — sweet confident female
        )

        // Complete curated catalog of official ElevenLabs real female voices (100% female — ZERO male voices)
        val CURATED_ELEVENLABS_FEMALE_VOICES: List<ElevenLabsFemaleVoice> = listOf(
            ElevenLabsFemaleVoice("EXAVITQu4vr4xnSDxMaL", "Sarah (Soft Romantic)", "Soft, silky, warm real female voice", "Multilingual"),
            ElevenLabsFemaleVoice("9BWtsMINqrJLrRacOk9x", "Aria (Sweet & Expressive)", "Warm gentle breathy cute female voice", "Multilingual"),
            ElevenLabsFemaleVoice("XB0fDUnXU5powFXDhCwa", "Charlotte (Velvet Calm)", "Soothing soft romantic female voice", "Multilingual"),
            ElevenLabsFemaleVoice("cgSgspJ2msm6clMCkdW9", "Jessica (Bright Cute)", "Crystal-clear lively young female voice", "Multilingual"),
            ElevenLabsFemaleVoice("21m00Tcm4TlvDq8ikWAM", "Rachel (Poised & Warm)", "Graceful well-articulated female voice", "Multilingual"),
            ElevenLabsFemaleVoice("pFZP5JQG7iQjIQuC4Bku", "Lily (Dreamy Tender)", "Tender poetic affectionate female voice", "Multilingual"),
            ElevenLabsFemaleVoice("Xb7hH8MSUJpSbSDYk0k2", "Alice (Sweet Bubbly)", "Friendly cute lively young female voice", "Multilingual"),
            ElevenLabsFemaleVoice("XrExE9yKIg1WjnnlVkGX", "Matilda (Warm Storyteller)", "Gentle caring melodic female voice", "Multilingual"),
            ElevenLabsFemaleVoice("FGY2WhTYpPnrIDTdsKH5", "Laura (Cheerful Cute)", "Sunny upbeat cute young female voice", "Multilingual"),
            ElevenLabsFemaleVoice("AZnzlk1XvdvUeBnXmlld", "Domi (Vibrant Girl)", "Confident crisp expressive female voice", "Multilingual"),
            ElevenLabsFemaleVoice("MF3mGyEYCl7XYWbV9V6O", "Elli (Youthful Cute)", "Sweet high-clarity cute girl voice", "Multilingual"),
            ElevenLabsFemaleVoice("jsCqWAovK2LkecY7zXl4", "Freya (Melodic Soft)", "Smooth lyrical expressive female voice", "Multilingual"),
            ElevenLabsFemaleVoice("jBpfuIE2acCO8z3wKNLl", "Gigi (Playful Anime Cute)", "Cute animated playful girl voice", "Multilingual"),
            ElevenLabsFemaleVoice("z9fAnlkpzviPz146aGWa", "Glinda (Fairy Soft)", "Whimsical dreamy gentle female voice", "Multilingual"),
            ElevenLabsFemaleVoice("oWAxZDx7w5VEj9dGsTzz", "Grace (Sweet Gentle)", "Polite tender soft-spoken female voice", "Multilingual"),
            ElevenLabsFemaleVoice("zrHiDhphv9ZnVXBqCLjz", "Mimi (Cute Sweetheart)", "Adorable delicate cute female voice", "Multilingual"),
            ElevenLabsFemaleVoice("piTKgcLEGmPE4e6mEKli", "Nicole (Soft Whisper)", "Intimate breathy romantic female voice", "Multilingual"),
            ElevenLabsFemaleVoice("pMsXgVXv3BLzUgSXRplE", "Serena (Pleasant Calm)", "Warm soothing affectionate female voice", "Multilingual"),
            ElevenLabsFemaleVoice("LcfcDJNUP1GQjkzn1xUU", "Emily (Serene Soft)", "Calm sweet crystal-clear female voice", "Multilingual"),
            ElevenLabsFemaleVoice("ThT5KcBeYPX3keUQqHPh", "Dorothy (Sweet Narrative)", "Warm friendly storytelling female voice", "Multilingual")
        )

        fun isStrictlyFemaleVoice(name: String, genderLabel: String, description: String = ""): Boolean {
            val g = genderLabel.trim().lowercase(Locale.ROOT)
            if (g == "male" || g == "man" || g == "boy" || g == "masculine") return false

            val lowerName = name.trim().lowercase(Locale.ROOT)
            val lowerDesc = description.trim().lowercase(Locale.ROOT)
            if (lowerName.contains("male") && !lowerName.contains("female")) return false
            if (lowerDesc.contains(" male") || lowerDesc.startsWith("male ") || lowerDesc.contains("man's voice")) return false

            val nameTokens = lowerName.split(Regex("[^a-z]+")).filter { it.isNotBlank() }
            if (nameTokens.any { it in BLOCKED_MALE_NAMES }) return false

            // Accept explicitly female-labeled voices, OR known female names when gender label is empty
            if (g == "female" || g == "woman" || g == "girl") return true
            val knownFemaleHints = listOf(
                "nana", "nanachan", "aria", "bella", "charlotte", "jessica", "rachel",
                "sarah", "lily", "alice", "matilda", "elli", "laura", "freya", "gigi",
                "glinda", "grace", "mimi", "nicole", "serena", "domi", "emily", "dorothy",
                "zara", "aanya", "meera", "kavya", "riya", "priya", "ananya", "diya", "female", "girl"
            )
            return knownFemaleHints.any { it in lowerName || it in lowerDesc }
        }
    }

    private fun resolveApiKey(): String {
        val fromRuntime = runtimeApiKey.trim()
        if (fromRuntime.isNotEmpty()) return fromRuntime
        return try {
            val raw = BuildConfig.ELEVENLABS_API_KEY.trim()
            if (raw.startsWith("YOUR_") || raw.isBlank()) "" else raw
        } catch (_: Throwable) {
            ""
        }
    }

    fun isConfigured(): Boolean = resolveApiKey().length >= 16

    /**
     * Fetches ALL real female voices from the connected ElevenLabs account (strictly zero male voices),
     * merged with the verified 20-voice ElevenLabs female catalog so User Settings ALWAYS shows all female voices.
     */
    suspend fun fetchRealFemaleVoices(): List<ElevenLabsFemaleVoice> = withContext(Dispatchers.IO) {
        val apiKey = resolveApiKey()
        if (apiKey.length >= 16 && ZaraOfflineBrain.isInternetAvailable(appContext)) {
            if (cachedFemaleCatalog.isEmpty()) {
                loadFemaleCatalogFromApi(apiKey)
            }
        }
        val merged = LinkedHashMap<String, ElevenLabsFemaleVoice>()
        for (v in cachedFemaleCatalog) {
            if (isStrictlyFemaleVoice(v.name, "female", v.description)) {
                merged[v.voiceId] = v
            }
        }
        for (v in CURATED_ELEVENLABS_FEMALE_VOICES) {
            merged.putIfAbsent(v.voiceId, v)
        }
        merged.values.toList()
    }

    private fun loadFemaleCatalogFromApi(apiKey: String): List<ElevenLabsFemaleVoice> {
        try {
            val url = URL("https://api.elevenlabs.io/v1/voices")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("xi-api-key", apiKey)
            }
            try {
                if (conn.responseCode in 200..299) {
                    val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val voices = JSONObject(body).optJSONArray("voices")
                    if (voices != null) {
                        val females = mutableListOf<ElevenLabsFemaleVoice>()
                        for (i in 0 until voices.length()) {
                            val v = voices.getJSONObject(i)
                            val name = v.optString("name", "").trim()
                            val vid = v.optString("voice_id", "").trim()
                            val labels = v.optJSONObject("labels")
                            val gender = labels?.optString("gender", "").orEmpty()
                            val accent = labels?.optString("accent", "").orEmpty()
                            val desc = labels?.optString("description", "").orEmpty()
                                .ifBlank { v.optString("description", "") }
                            if (vid.isNotBlank() && isStrictlyFemaleVoice(name, gender, desc)) {
                                females.add(
                                    ElevenLabsFemaleVoice(
                                        voiceId = vid,
                                        name = name,
                                        description = desc.ifBlank { "Real Cute Female Voice" },
                                        accent = accent.ifBlank { "Multilingual" }
                                    )
                                )
                            }
                        }
                        if (females.isNotEmpty()) {
                            cachedFemaleCatalog = females
                        }
                        return females
                    }
                }
            } finally {
                conn.disconnect()
            }
        } catch (e: Exception) {
            Log.w(EL_TAG, "Female voice catalog fetch failed: ${e.message}")
        }
        return emptyList()
    }

    suspend fun speakWithNanachan(
        text: String,
        onStarted: () -> Unit,
        onFinished: () -> Unit
    ): Boolean {
        val apiKey = resolveApiKey()
        if (apiKey.length < 16 || text.isBlank()) return false

        val audioFile = withContext(Dispatchers.IO) {
            try {
                val voiceId = resolveStrictFemaleVoiceId(apiKey) ?: return@withContext null
                val hash = "${voiceId}_${text}".hashCode().toUInt().toString(16)
                val cacheDir = File(appContext.cacheDir, "zara_el_tts").apply { mkdirs() }
                val outFile = File(cacheDir, "clip_$hash.mp3")
                if (outFile.exists() && outFile.length() > 512L) {
                    return@withContext outFile
                }

                val url = URL("https://api.elevenlabs.io/v1/text-to-speech/$voiceId?output_format=mp3_44100_128")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 12_000
                    readTimeout = 20_000
                    doOutput = true
                    setRequestProperty("xi-api-key", apiKey)
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("Accept", "audio/mpeg")
                }

                val payload = JSONObject().apply {
                    put("text", text)
                    put("model_id", "eleven_multilingual_v2")
                    put(
                        "voice_settings",
                        JSONObject().apply {
                            put("stability", 0.44)
                            put("similarity_boost", 0.82)
                            put("style", 0.38)
                            put("use_speaker_boost", true)
                        }
                    )
                }

                try {
                    conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                    if (conn.responseCode !in 200..299) {
                        Log.w(EL_TAG, "ElevenLabs TTS HTTP ${conn.responseCode}")
                        return@withContext null
                    }
                    conn.inputStream.use { input ->
                        outFile.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                    if (outFile.length() > 512L) outFile else null
                } finally {
                    conn.disconnect()
                }
            } catch (e: Exception) {
                Log.w(EL_TAG, "ElevenLabs synthesis failed: ${e.message}")
                null
            }
        } ?: return false

        return withContext(Dispatchers.Main) {
            try {
                stopPlayback()
                val player = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    setVolume(1.0f, 1.0f)
                    setDataSource(audioFile.absolutePath)
                    setOnCompletionListener {
                        onFinished()
                    }
                    setOnErrorListener { _, _, _ ->
                        onFinished()
                        true
                    }
                    prepare()
                    onStarted()
                    start()
                }
                mediaPlayer = player
                true
            } catch (e: Exception) {
                Log.w(EL_TAG, "ElevenLabs MediaPlayer error: ${e.message}")
                onFinished()
                false
            }
        }
    }

    private fun resolveStrictFemaleVoiceId(apiKey: String): String? {
        val rawKeyword = preferredVoiceKeyword.trim()
        // If user directly picked a real ElevenLabs voice_id from the female list (prefix "el:")
        if (rawKeyword.startsWith("el:")) {
            val directId = rawKeyword.removePrefix("el:").trim()
            if (directId.isNotBlank()) return directId
        }

        val keyword = rawKeyword.lowercase(Locale.ROOT).ifBlank { "nanachan" }
        cachedVoiceIdsByKeyword[keyword]?.let { return it }

        val females = cachedFemaleCatalog.ifEmpty { loadFemaleCatalogFromApi(apiKey) }
        if (females.isNotEmpty()) {
            // Exact keyword match first (e.g., nanachan, aria, bella, charlotte, jessica, rachel, lily, alice)
            val directMatch = females.firstOrNull { it.name.contains(keyword, ignoreCase = true) }
            if (directMatch != null) {
                cachedVoiceIdsByKeyword[keyword] = directMatch.voiceId
                return directMatch.voiceId
            }

            // Deterministic distinct female voice slot per preset so every preset sounds uniquely female
            val slotIndex = when (keyword) {
                "nanachan" -> 0
                "aria" -> 1
                "bella" -> 2
                "charlotte" -> 3
                "jessica" -> 4
                "rachel" -> 5
                "lily" -> 6
                "alice" -> 7
                else -> 0
            }
            val chosen = females[slotIndex % females.size].voiceId
            cachedVoiceIdsByKeyword[keyword] = chosen
            return chosen
        }

        val explicit = runtimeVoiceId.trim()
        if (explicit.isNotEmpty() && keyword == "nanachan" && CURATED_ELEVENLABS_FEMALE_VOICES.any { it.voiceId == explicit }) {
            return explicit
        }

        // Safe verified official ElevenLabs female voice fallback (never male!)
        return VERIFIED_FEMALE_FALLBACK_IDS[keyword] ?: VERIFIED_FEMALE_FALLBACK_IDS["aria"]
    }

    fun stopPlayback() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }

    fun release() {
        stopPlayback()
    }
}
