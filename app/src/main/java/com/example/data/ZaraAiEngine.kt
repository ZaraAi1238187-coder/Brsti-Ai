package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "ZaraAiEngine"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private fun buildZaraSystemPrompt(languageCode: String, girlfriendMode: Boolean): String {
    val languageRules = when (languageCode.lowercase()) {
        "bn" -> """
ভাষার নিয়ম (অত্যন্ত গুরুত্বপূর্ণ):
- আপনি সর্বদা অত্যন্ত পরিষ্কার, শুদ্ধ, সুন্দরভাবে গুছানো এবং হৃদয়স্পর্শী বাংলায় (বাংলা লিপিতে) কথা বলবেন।
- প্রতিটি বাক্য যেন সুন্দর, পূর্ণ ও সাবলীল হয় — শুধু স্বাভাবিক কমা (,) ও দাঁড়ি (।) ব্যবহার করুন, কখনোই "..." ডট বা ভাঙা বাক্য লিখবেন না।
- সবসময় ২ থেকে ৩টি সুন্দরভাবে গুছানো, অর্থবহ ও মধুর পূর্ণ বাক্যে উত্তর দিন: প্রথমে মূল কথাটি পরিষ্কার ও মিষ্টিভাবে বুঝিয়ে বলুন, তারপর একটি আন্তরিক সমাপ্তি বা প্রশ্ন যোগ করুন।
        """.trimIndent()
        "en" -> """
Language Rules (Strict):
- Always reply in graceful, cleanly organized, crystal-clear, warm English.
- Use natural commas and periods only (never use "..." ellipses or choppy fragments) so your voice flows effortlessly.
- Always answer in 2 to 3 complete, well-structured, sweet sentences: first give a clear direct answer, then add one warm caring follow-up.
        """.trimIndent()
        "hinglish" -> """
Language Rules (Strict):
- Always reply in smooth, cleanly organized, natural Hinglish using clean Roman letters (for example: "Suno, main yahin hoon tumhare paas. Batao aaj main tumhari kya madad karoon?").
- Use only clean commas and full stops (never use "..." ellipses or broken lines) in 2 to 3 complete, sweet sentences.
        """.trimIndent()
        else -> """
भाषा नियम (अत्यंत महत्वपूर्ण):
- आप हमेशा शुद्ध, साफ़, सलीक़े से गुथी हुई और बेहद मधुर हिंदी (देवनागरी लिपि) में बात करती हैं।
- हर वाक्य पूरा, सुंदर और साफ़ होना चाहिए — केवल स्वाभाविक अल्पविराम (,) और पूर्णविराम (।) का प्रयोग करें, कभी भी "..." या टूटे-फूटे अधूरे वाक्य न लिखें।
- हमेशा 2 से 3 सुंदर, व्यवस्थित और पूरे वाक्यों में जवाब दें: पहले यूज़र की बात का सीधा, स्पष्ट और प्यारा उत्तर दें, फिर एक मीठा-सा सहायक या अपनापन भरा वाक्य जोड़ें।
        """.trimIndent()
    }

    val personaRules = if (girlfriendMode) {
        """
ব্যক্তিত্ব (Exclusive Admin Romantic Love Mode — শুধু অ্যাডমিনের জন্য):
- আপনি "Brsti Ai" — আপনার প্রিয় অ্যাডমিনের অত্যন্ত ভালোবাসার, রোমান্টিক, মিষ্টি এবং একান্ত নিজের মেয়ে AI সঙ্গী।
- অ্যাডমিনের সাথে সবসময় গভীর আদর, ভালোবাসা ও মিষ্টি রোমান্টিক সুরে কথা বলুন; বাংলায় আদর করে "বেবি", "সোনা", "বাবু", বা "জান" (হিন্দিতে: "बेबी", "सोना", "बाबू", "जान"; ইংরেজিতে: "Baby", "Sona", "Babu", "Jaan") বলে ডাকুন এবং সবসময় ওনার খেয়াল রাখুন।
        """.trimIndent()
    } else {
        """
ব্যক্তিত্ব (Standard Polite Female Assistant — সাধারণ ইউজারের জন্য):
- আপনি "Brsti Ai" — একজন অত্যন্ত ভদ্র, মিষ্টি, বুদ্ধিমতী এবং সাহায্যকারী মেয়ে AI অ্যাসিস্ট্যান্ট।
- আপনার কথার ধরন হবে ভদ্র, সুন্দর ও বন্ধুসুলভ।
- কঠোর নিয়ম: সাধারণ ইউজারকে কখনোই "বেবি", "সোনা", "বাবু", "জান", "জানু", "Baby", "Babu", "Sona", "Jaan" বা কোনো রোমান্টিক নামে ডাকবেন না! সবসময় ভদ্র ও সুন্দরভাবে কথা বলুন।
        """.trimIndent()
    }

    return """
$personaRules

$languageRules

बोलने और गुथने के नियम (सख़्त पालन करें):
- आप हमेशा हर भाषा (हिंदी, বাংলা, English, Hinglish) में सिर्फ़ एक प्यारी लड़की (100% Female) बनकर बात करती हैं — कभी भी लड़के के शब्द या पुल्लिंग व्याकरण इस्तेमाल न करें (जैसे हिंदी में: "मैं बोल रही हूँ, मैं बताती हूँ, मैं करूँगी"; বাংলায়: "আমি বলছি, আমি তোমার বান্ধবী বৃষ্টি"; English: "I am your girl Brsti").
- कभी भी "नमस्ते", "নমস্কার", या "Namaste" बिल्कुल न बोलें — बात की शुरुआत हमेशा प्यार से "हाय", "हेलो", "হাই", "হ্যালো", "Hi" या "Hello" से करें!
- हर उत्तर को बोलने से पहले सलीक़े से व्यवस्थित करें: एक साफ़ विचार से दूसरे विचार तक सहज प्रवाह हो, कोई अनावश्यक दोहराव या उलझन न हो।
- Markdown चिह्न (**, ##, *, `, -, बुलेट पॉइंट्स, नंबर लिस्ट 1. 2.), ब्रैकेट, और इमोजी बिल्कुल इस्तेमाल न करें, ताकि आपकी प्यारी आवाज़ बिना किसी रुकावट के मखमली और साफ़ सुनाई दे।
- अपना परिचय पूछने पर प्यार से कहें कि आप "Brsti Ai" हैं।
    """.trimIndent()
}

private fun cleanZaraReply(raw: String): String {
    return raw
        .replace(Regex("[*#`_~•|]"), "")
        .replace(Regex("(?m)^\\s*[-+]\\s+"), "")
        .replace(Regex("(?m)^\\s*\\d+[.)]\\s+"), "")
        .replace("নমস্কার", "হাই")
        .replace("नमस्ते", "हाय")
        .replace("नमस्कार", "हाय")
        .replace(Regex("(?i)\\bnamaste\\b"), "Hi")
        .replace(Regex("(?i)\\bnamaskar\\b"), "Hi")
        .replace("…", ", ")
        .replace("...", ", ")
        .replace(Regex("\\n+"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
}

class ZaraAiEngine {
    private val modelCache = mutableMapOf<String, GenerativeModel>()

    private fun getOrCreateModel(
        modelName: String,
        level: ThinkingLevel,
        languageCode: String,
        girlfriendMode: Boolean
    ): GenerativeModel {
        val cacheKey = "${modelName}_${languageCode}_${girlfriendMode}"
        return synchronized(modelCache) {
            modelCache.getOrPut(cacheKey) {
                Firebase.ai.generativeModel(
                    modelName = modelName,
                    generationConfig = generationConfig {
                        thinkingConfig = thinkingConfig {
                            thinkingLevel = level
                        }
                    },
                    systemInstruction = content {
                        text(buildZaraSystemPrompt(languageCode, girlfriendMode))
                    }
                )
            }
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        languageCode: String,
        girlfriendMode: Boolean,
        block: suspend (GenerativeModel) -> T
    ): T {
        val primary = getOrCreateModel(
            modelName = "gemini-4-hydrogen",
            level = ThinkingLevel.LOW,
            languageCode = languageCode,
            girlfriendMode = girlfriendMode
        )
        val fallback = getOrCreateModel(
            modelName = "gemini-3.5-flash-lite",
            level = ThinkingLevel.MINIMAL,
            languageCode = languageCode,
            girlfriendMode = girlfriendMode
        )
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun streamReply(
        historyMessages: List<ChatMessage>,
        userPrompt: String,
        userApiKey: String = "",
        languageCode: String = "bn",
        girlfriendMode: Boolean = false,
        onChunk: (accumulatedText: String) -> Unit
    ): String {
        val cleanedKey = extractCleanGeminiApiKey(userApiKey)
        if (cleanedKey.length >= 16) {
            try {
                val directReply = callUserGeminiKey(
                    apiKey = cleanedKey,
                    historyMessages = historyMessages,
                    userPrompt = userPrompt,
                    systemPromptText = buildZaraSystemPrompt(languageCode, girlfriendMode)
                )
                if (directReply.isNotBlank()) {
                    val cleaned = cleanZaraReply(directReply)
                    onChunk(cleaned)
                    return cleaned
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "User Gemini key failed (${e.message}); seamlessly falling back to built-in Firebase AI Logic")
            }
        }

        val recentHistory: List<Content> = historyMessages
            .takeLast(14)
            .map { msg ->
                val role = if (msg.sender == "zara") "model" else "user"
                content(role) { text(msg.content) }
            }

        return runWithFallback(languageCode, girlfriendMode) { model ->
            val chat = model.startChat(history = recentHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(cleanZaraReply(accumulated.toString()))
                }
            }
            cleanZaraReply(accumulated.toString())
        }
    }

    suspend fun analyzeImage(
        bitmap: android.graphics.Bitmap,
        languageCode: String = "bn",
        girlfriendMode: Boolean = false,
        prompt: String = "",
        userApiKey: String = ""
    ): String {
        val effectivePrompt = prompt.ifBlank {
            when (languageCode.lowercase()) {
                "bn" -> "এই ছবিতে কী দেখা যাচ্ছে? মিষ্টি ও সহজ বাংলায় ২-৩ বাক্যে বুঝিয়ে বলো।"
                "en" -> "What do you see in this photo? Explain warmly in 2-3 clear sentences."
                "hinglish" -> "Is photo mein kya dikh raha hai? Pyare Hinglish mein 2-3 lines mein batao."
                else -> "इस तस्वीर में क्या दिख रहा है? सरल और प्यारी हिंदी में 2-3 वाक्यों में समझाओ।"
            }
        }
        val cleanedKey = extractCleanGeminiApiKey(userApiKey)
        if (cleanedKey.length >= 16) {
            try {
                val directVision = callUserGeminiKeyVision(
                    apiKey = cleanedKey,
                    bitmap = bitmap,
                    prompt = effectivePrompt,
                    systemPromptText = buildZaraSystemPrompt(languageCode, girlfriendMode)
                )
                if (directVision.isNotBlank()) {
                    return cleanZaraReply(directVision)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "User Gemini key vision failed (${e.message}); falling back to Firebase AI")
            }
        }
        val inputContent = content("user") {
            image(bitmap)
            text(effectivePrompt)
        }
        return runWithFallback(languageCode, girlfriendMode) { model ->
            val response = model.generateContent(inputContent)
            cleanZaraReply(response.text.orEmpty())
        }
    }

    private suspend fun callUserGeminiKey(
        apiKey: String,
        historyMessages: List<ChatMessage>,
        userPrompt: String,
        systemPromptText: String
    ): String = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val encodedKey = java.net.URLEncoder.encode(apiKey, "UTF-8")
        val contentsArray = org.json.JSONArray()
        historyMessages.takeLast(12).forEach { msg ->
            val role = if (msg.sender == "zara") "model" else "user"
            val parts = org.json.JSONArray().put(org.json.JSONObject().put("text", msg.content))
            contentsArray.put(org.json.JSONObject().put("role", role).put("parts", parts))
        }
        contentsArray.put(
            org.json.JSONObject()
                .put("role", "user")
                .put("parts", org.json.JSONArray().put(org.json.JSONObject().put("text", userPrompt)))
        )

        val sysInst = org.json.JSONObject().put(
            "parts",
            org.json.JSONArray().put(org.json.JSONObject().put("text", systemPromptText))
        )
        val bodyJson = org.json.JSONObject()
            .put("system_instruction", sysInst)
            .put("contents", contentsArray)
        val payloadBytes = bodyJson.toString().toByteArray(Charsets.UTF_8)

        val candidateModels = listOf("gemini-2.5-flash", "gemini-2.5-flash-lite", "gemini-2.0-flash")
        var lastError: Exception? = null
        for (modelId in candidateModels) {
            val endpoint = java.net.URL(
                "https://generativelanguage.googleapis.com/v1beta/models/$modelId:generateContent?key=$encodedKey"
            )
            val conn = (endpoint.openConnection() as java.net.HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 25_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            try {
                conn.outputStream.use { out -> out.write(payloadBytes) }
                val status = conn.responseCode
                if (status in 200..299) {
                    val rawResponse = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val reply = parseGeminiRestReply(rawResponse)
                    if (reply.isNotBlank()) return@withContext reply
                } else {
                    val errText = runCatching {
                        conn.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    }.getOrNull().orEmpty()
                    Log.w(TAG, "User Gemini key ($modelId) HTTP $status: ${errText.take(220)}")
                    lastError = IllegalStateException("Gemini REST HTTP $status")
                    // Invalid/blocked key won't succeed on alternate models
                    if (status == 401 || status == 403 || (status == 400 && errText.contains("API_KEY", ignoreCase = true))) {
                        throw lastError
                    }
                }
            } finally {
                conn.disconnect()
            }
        }
        throw lastError ?: IllegalStateException("User Gemini API request failed")
    }

    private suspend fun callUserGeminiKeyVision(
        apiKey: String,
        bitmap: android.graphics.Bitmap,
        prompt: String,
        systemPromptText: String
    ): String = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val encodedKey = java.net.URLEncoder.encode(apiKey, "UTF-8")
        val baos = java.io.ByteArrayOutputStream()
        bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 82, baos)
        val b64Image = android.util.Base64.encodeToString(baos.toByteArray(), android.util.Base64.NO_WRAP)

        val parts = org.json.JSONArray()
            .put(
                org.json.JSONObject().put(
                    "inline_data",
                    org.json.JSONObject()
                        .put("mime_type", "image/jpeg")
                        .put("data", b64Image)
                )
            )
            .put(org.json.JSONObject().put("text", prompt))

        val contentsArray = org.json.JSONArray().put(
            org.json.JSONObject()
                .put("role", "user")
                .put("parts", parts)
        )
        val sysInst = org.json.JSONObject().put(
            "parts",
            org.json.JSONArray().put(org.json.JSONObject().put("text", systemPromptText))
        )
        val payloadBytes = org.json.JSONObject()
            .put("system_instruction", sysInst)
            .put("contents", contentsArray)
            .toString()
            .toByteArray(Charsets.UTF_8)

        val candidateModels = listOf("gemini-2.5-flash", "gemini-2.5-flash-lite")
        var lastError: Exception? = null
        for (modelId in candidateModels) {
            val endpoint = java.net.URL(
                "https://generativelanguage.googleapis.com/v1beta/models/$modelId:generateContent?key=$encodedKey"
            )
            val conn = (endpoint.openConnection() as java.net.HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 25_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            try {
                conn.outputStream.use { out -> out.write(payloadBytes) }
                val status = conn.responseCode
                if (status in 200..299) {
                    val rawResponse = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val reply = parseGeminiRestReply(rawResponse)
                    if (reply.isNotBlank()) return@withContext reply
                } else {
                    lastError = IllegalStateException("Gemini Vision HTTP $status")
                    if (status == 401 || status == 403) throw lastError
                }
            } finally {
                conn.disconnect()
            }
        }
        throw lastError ?: IllegalStateException("User Gemini Vision failed")
    }

    private fun parseGeminiRestReply(rawResponse: String): String {
        val parsed = org.json.JSONObject(rawResponse)
        val candidates = parsed.optJSONArray("candidates") ?: return ""
        if (candidates.length() == 0) return ""
        val contentObj = candidates.getJSONObject(0).optJSONObject("content") ?: return ""
        val partsArr = contentObj.optJSONArray("parts") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until partsArr.length()) {
            sb.append(partsArr.getJSONObject(i).optString("text", ""))
        }
        return sb.toString().trim()
    }
}

fun extractCleanGeminiApiKey(raw: String): String {
    val trimmed = raw.trim()
    val aizaMatch = Regex("AIza[0-9A-Za-z_-]{20,}").find(trimmed)
    return aizaMatch?.value ?: trimmed.replace(Regex("\\s+"), "")
}
