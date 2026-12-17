package com.example.ui

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.extractCleanGeminiApiKey
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Exclusive Super-Admin-Only AI Creator Suite (STRICTLY HIDDEN from regular users!):
 * 1. AI App Builder (generates live playable HTML5/PWA app/game + full Android APK Studio/CI ZIP project)
 * 2. AI Website Builder & Live Preview (generates responsive website synced with Firebase & exports HTML)
 * 3. AI 3D Character Motion & Video Studio (choreographs Zara 3D animation + voice + saves HD poster/frame)
 * 4. AI Marketing & YouTube Long-Video Studio (full script, SEO title/tags, HD 1280x720 thumbnail export & YouTube share)
 */
@Composable
fun SuperAdminCreatorStudioScreen(
    adminLanguage: String,
    savedAdminApiKey: String = "",
    fallbackGeminiKey: String = "",
    onSaveAdminApiKey: (String) -> Unit = {},
    onSpeakDialogue: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ui = remember(adminLanguage) { zaraUiStrings(adminLanguage) }
    val lang = adminLanguage.lowercase()

    var selectedTab by remember { mutableIntStateOf(0) }
    var promptInput by remember { mutableStateOf("") }
    var isBusy by remember { mutableStateOf(false) }

    var generatedHtmlApp by remember { mutableStateOf("") }
    var generatedAppTitle by remember { mutableStateOf("Brsti Studio App") }
    var generatedWebsiteHtml by remember { mutableStateOf("") }
    var generatedVideoScript by remember { mutableStateOf("") }
    var generatedMarketingPlan by remember { mutableStateOf("") }
    var active3dActionSpeaking by remember { mutableStateOf(false) }
    var statusError by remember { mutableStateOf<String?>(null) }

    var adminKeyDraft by remember(savedAdminApiKey) { mutableStateOf(savedAdminApiKey) }
    var showApiKeyPanel by remember { mutableStateOf(false) }
    var showKeyText by remember { mutableStateOf(false) }

    val activeStudioKey = remember(savedAdminApiKey, fallbackGeminiKey) {
        extractCleanGeminiApiKey(savedAdminApiKey.ifBlank { fallbackGeminiKey })
    }
    val hasActiveStudioKey = activeStudioKey.length >= 16

    val primaryFirebaseModel by remember {
        lazy {
            Firebase.ai.generativeModel(
                modelName = "gemini-4-hydrogen",
                generationConfig = generationConfig {
                    thinkingConfig = thinkingConfig {
                        thinkingLevel = ThinkingLevel.LOW
                    }
                }
            )
        }
    }
    val fallbackFirebaseModel by remember {
        lazy {
            Firebase.ai.generativeModel(
                modelName = "gemini-3.5-flash-lite",
                generationConfig = generationConfig {
                    thinkingConfig = thinkingConfig {
                        thinkingLevel = ThinkingLevel.MINIMAL
                    }
                }
            )
        }
    }

    LaunchedEffect(savedAdminApiKey) {
        if (savedAdminApiKey.isNotBlank() && adminKeyDraft != savedAdminApiKey) {
            adminKeyDraft = savedAdminApiKey
        }
    }

    suspend fun callAiStudioRest(apiKey: String, fullPrompt: String): String = withContext(Dispatchers.IO) {
        val encodedKey = URLEncoder.encode(apiKey, "UTF-8")
        val payloadBytes = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject()
                        .put("role", "user")
                        .put("parts", JSONArray().put(JSONObject().put("text", fullPrompt)))
                )
            )
            put(
                "generationConfig",
                JSONObject().put("maxOutputTokens", 8192)
            )
        }.toString().toByteArray(Charsets.UTF_8)

        val candidateModels = listOf("gemini-2.5-flash", "gemini-2.5-flash-lite", "gemini-2.0-flash")
        var lastErr: Exception? = null
        for (modelId in candidateModels) {
            val endpoint = URL("https://generativelanguage.googleapis.com/v1beta/models/$modelId:generateContent?key=$encodedKey")
            val conn = (endpoint.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 45_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            try {
                conn.outputStream.use { it.write(payloadBytes) }
                val code = conn.responseCode
                if (code in 200..299) {
                    val raw = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                    val candidates = JSONObject(raw).optJSONArray("candidates") ?: continue
                    if (candidates.length() == 0) continue
                    val parts = candidates.getJSONObject(0).optJSONObject("content")?.optJSONArray("parts") ?: continue
                    val sb = StringBuilder()
                    for (i in 0 until parts.length()) {
                        sb.append(parts.getJSONObject(i).optString("text", ""))
                    }
                    val result = sb.toString().trim()
                    if (result.isNotBlank()) return@withContext result
                } else {
                    val errBody = runCatching {
                        conn.errorStream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    }.getOrNull().orEmpty().take(200)
                    lastErr = IllegalStateException("AI Studio Key HTTP $code: $errBody")
                    if (code == 401 || code == 403 || (code == 400 && errBody.contains("API_KEY", ignoreCase = true))) {
                        throw lastErr
                    }
                }
            } finally {
                conn.disconnect()
            }
        }
        throw lastErr ?: IllegalStateException("AI Studio Key request failed")
    }

    suspend fun runStudioPrompt(systemInstruction: String, userRequest: String): String {
        val fullPrompt = "$systemInstruction\n\nREQUEST:\n$userRequest"
        // Priority 1: Direct AI Studio API Key (works cleanly on any device APK without App Check!)
        if (activeStudioKey.length >= 16) {
            return callAiStudioRest(activeStudioKey, fullPrompt)
        }
        // Priority 2: Firebase AI Logic with explicit ThinkingLevel + automatic failover
        return try {
            withTimeout(25_000L) {
                withContext(Dispatchers.IO) {
                    primaryFirebaseModel.generateContent(fullPrompt).text?.trim().orEmpty()
                }
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            withTimeout(35_000L) {
                withContext(Dispatchers.IO) {
                    fallbackFirebaseModel.generateContent(fullPrompt).text?.trim().orEmpty()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = e.message.orEmpty()
            if ("app check" in msg.lowercase() || "403" in msg) {
                throw e
            }
            withTimeout(35_000L) {
                withContext(Dispatchers.IO) {
                    fallbackFirebaseModel.generateContent(fullPrompt).text?.trim().orEmpty()
                }
            }
        }
    }

    fun cleanCodeFence(raw: String): String {
        val trimmed = raw.trim()
        val htmlMatch = Regex("(?is)<!DOCTYPE\\s+html.*</html>|<html.*</html>").find(trimmed)
        if (htmlMatch != null) return htmlMatch.value.trim()
        return trimmed
            .removePrefix("```html")
            .removePrefix("```HTML")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
    }

    HighGraphicsBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("studio_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = NeonCyan
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ui.superAdminStudioTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (hasActiveStudioKey) {
                            "Super Admin Exclusive · AI Studio Key Active"
                        } else {
                            "Super Admin Exclusive · Firebase AI Powered"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasActiveStudioKey) EmeraldPulse else SolarAmber
                    )
                }
            }

            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = ObsidianDeep.copy(alpha = 0.85f),
                contentColor = NeonCyan,
                edgePadding = 12.dp
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("App Builder") },
                    icon = { Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Website Builder") },
                    icon = { Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("3D Video Studio") },
                    icon = { Icon(Icons.Default.MovieCreation, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                Tab(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    text = { Text("YouTube & Marketing") },
                    icon = { Icon(Icons.Default.Campaign, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val hintText = when (selectedTab) {
                    0 -> "Describe the mobile app to build (e.g., Fitness tracker with timer & dark neon UI)..."
                    1 -> "Describe the website to build (e.g., Brsti Ai Pro 7-day/30-day License Store with checkout)..."
                    2 -> "Direct the 3D character scene & dialogue (e.g., Brsti smiling and introducing our brand in Hindi)..."
                    else -> "Enter YouTube video topic or product to market (e.g., Brsti Ai Full Review 10-min Video)..."
                }

                // Ultra-HD Holographic AI Creator Studio Hero Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .border(1.2.dp, NeonCyan.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_zara_studio_hero_1797436582130),
                        contentDescription = "Brsti Ai Creator Studio Hero Art",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        ObsidianDeep.copy(alpha = 0.86f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(14.dp)
                    ) {
                        Text(
                            text = "BRSTI ULTRA-HD CREATOR SUITE",
                            color = NeonCyan,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.5.sp,
                            letterSpacing = 1.2.sp
                        )
                        Text(
                            text = ui.superAdminStudioDesc,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    }
                }

                // Admin-Only AI Studio API Key Card (compact status bar + expandable paste box)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ObsidianSurfaceElevated.copy(alpha = 0.88f),
                    border = BorderStroke(
                        1.dp,
                        if (hasActiveStudioKey) EmeraldPulse.copy(alpha = 0.55f) else NeonCyan.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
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
                                    imageVector = Icons.Default.Key,
                                    contentDescription = null,
                                    tint = if (hasActiveStudioKey) EmeraldPulse else NeonCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = when (lang) {
                                            "en" -> "Admin AI Studio API Key (Admin Only)"
                                            "hi" -> "एडमिन AI Studio API Key (केवल एडमिन)"
                                            else -> "অ্যাডমিন AI Studio API Key (শুধু অ্যাডমিন)"
                                        },
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp
                                    )
                                    Text(
                                        text = if (hasActiveStudioKey) {
                                            when (lang) {
                                                "en" -> "Active • Direct Google AI Studio connected"
                                                "hi" -> "चालू • डायरेक्ट AI Studio से कनेक्टेड"
                                                else -> "সক্রিয় • সরাসরি AI Studio API চালু আছে"
                                            }
                                        } else {
                                            when (lang) {
                                                "en" -> "Paste AI Studio key if App Check blocks on phone"
                                                "hi" -> "फ़ोन पर App Check एरर आए तो AI Studio Key पेस्ट करें"
                                                else -> "ফোনে App Check সমস্যা হলে AI Studio Key পেস্ট করুন"
                                            }
                                        },
                                        color = if (hasActiveStudioKey) EmeraldPulse else TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            TextButton(
                                onClick = { showApiKeyPanel = !showApiKeyPanel },
                                modifier = Modifier.testTag("studio_toggle_api_key_panel")
                            ) {
                                Text(
                                    text = if (showApiKeyPanel) {
                                        if (lang == "en") "Hide" else if (lang == "hi") "बंद" else "লুকান"
                                    } else {
                                        if (hasActiveStudioKey) {
                                            if (lang == "en") "Change" else if (lang == "hi") "बदलें" else "পরিবর্তন"
                                        } else {
                                            if (lang == "en") "Add Key" else if (lang == "hi") "Key डालें" else "Key দিন"
                                        }
                                    },
                                    color = NeonCyan,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        AnimatedVisibility(visible = showApiKeyPanel) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = adminKeyDraft,
                                    onValueChange = { adminKeyDraft = it.trim() },
                                    singleLine = true,
                                    label = { Text("Google AI Studio API Key (AIza...)") },
                                    visualTransformation = if (showKeyText) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        TextButton(onClick = { showKeyText = !showKeyText }) {
                                            Text(if (showKeyText) "Hide" else "Show", color = NeonCyan, fontSize = 11.sp)
                                        }
                                    },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = NeonCyan,
                                        unfocusedBorderColor = ObsidianBorder,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("studio_admin_api_key_input")
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            val cleaned = extractCleanGeminiApiKey(adminKeyDraft)
                                            onSaveAdminApiKey(cleaned)
                                            statusError = null
                                            showApiKeyPanel = false
                                            Toast.makeText(
                                                context,
                                                if (cleaned.length >= 16) "Admin AI Studio Key saved!" else "Enter a valid AIza... key",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("studio_save_api_key_button"),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianDeep)
                                    ) {
                                        Text(
                                            text = when (lang) {
                                                "en" -> "Save Admin Key"
                                                "hi" -> "सेव करें"
                                                else -> "Key সেভ করুন"
                                            },
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    if (savedAdminApiKey.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = {
                                                adminKeyDraft = ""
                                                onSaveAdminApiKey("")
                                                Toast.makeText(context, "Admin key cleared", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.height(48.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.7f))
                                        ) {
                                            Text("Clear", color = CrimsonAlert)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 1-Click Official Zara Pro Website Template Quick-Fill (Tab 1)
                if (selectedTab == 1) {
                    OutlinedButton(
                        onClick = {
                            promptInput = "Build the official luxury Brsti Ai Pro website with animated cosmic dark-pink hero banner, 7-Day (₹199), 30-Day (₹499) & Lifetime (₹999) pricing cards, 6-digit license redemption guide, WhatsApp/Telegram instant support buttons, and responsive mobile layout."
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("studio_prefill_zara_website_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, EmeraldPulse.copy(alpha = 0.8f))
                    ) {
                        Icon(Icons.Default.Language, contentDescription = null, tint = EmeraldPulse, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "1-Click Official Brsti Pro Website Template",
                            color = EmeraldPulse,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }

                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColors = listOf(ElectricViolet, NeonCyan)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = promptInput,
                            onValueChange = { promptInput = it.take(500) },
                            label = { Text(hintText) },
                            minLines = 2,
                            maxLines = 4,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = ObsidianBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("studio_prompt_input")
                        )

                        Button(
                            onClick = {
                                val req = promptInput.trim()
                                if (req.isEmpty() || isBusy) return@Button
                                scope.launch {
                                    isBusy = true
                                    statusError = null
                                    try {
                                        when (selectedTab) {
                                            0 -> {
                                                val html = runStudioPrompt(
                                                    "You are a senior Android & HTML5 game/app builder. Return ONLY a single self-contained mobile-responsive HTML5+CSS+JS interactive app or playable game (full touch buttons/joystick controls, sound-free smooth 60fps canvas or Material dark neon UI, localStorage save, and <title> tag). No markdown explanation.",
                                                    req
                                                )
                                                val cleanedHtml = cleanCodeFence(html)
                                                generatedHtmlApp = cleanedHtml
                                                generatedAppTitle = extractHtmlTitle(cleanedHtml, req)
                                                Toast.makeText(
                                                    context,
                                                    when (lang) {
                                                        "en" -> "App generated! Preview live or export APK project ZIP."
                                                        "hi" -> "ऐप तैयार है! लाइव चलाएं या APK प्रोजेक्ट ZIP सेव करें।"
                                                        else -> "অ্যাপ তৈরি হয়ে গেছে! নিচে লাইভ চালান বা APK প্রজেক্ট ZIP সেভ করুন।"
                                                    },
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                            1 -> {
                                                val dbId = context.getString(R.string.firestore_database_id)
                                                val html = runStudioPrompt(
                                                    "You are an expert web designer. Return ONLY a complete single-file responsive HTML5+CSS+JS website with modern luxury dark aesthetic, pricing cards (7-Day, 30-Day, Lifetime), and clear CTA buttons. Mention Firestore DB '$dbId' in a ready-to-wire JS config block. Return pure HTML only.",
                                                    req
                                                )
                                                generatedWebsiteHtml = cleanCodeFence(html)
                                                Toast.makeText(context, "Live Website generated!", Toast.LENGTH_SHORT).show()
                                            }
                                            2 -> {
                                                val script = runStudioPrompt(
                                                    "You are a 3D character video director. Write a concise expressive 3-sentence Hindi dialogue for Brsti to speak aloud in this scene, followed by camera/motion cues. Keep the first line purely the Hindi dialogue to speak.",
                                                    req
                                                )
                                                generatedVideoScript = script
                                                val spokenLine = script.lines().firstOrNull { it.isNotBlank() }.orEmpty()
                                                if (spokenLine.isNotBlank()) {
                                                    active3dActionSpeaking = true
                                                    onSpeakDialogue(spokenLine)
                                                }
                                            }
                                            else -> {
                                                val plan = runStudioPrompt(
                                                    "You are a viral YouTube & Digital Marketing strategist. Produce: 1) Viral Clickable Title 2) Full Long-Video Script with 00:00 chapter timestamps 3) SEO Description & 15 Hashtags 4) Social Media Marketing Posting Plan.",
                                                    req
                                                )
                                                generatedMarketingPlan = plan
                                                Toast.makeText(context, "YouTube Long-Video & Marketing Pack ready!", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (e: Exception) {
                                        val rawErr = e.localizedMessage ?: "Unknown error"
                                        val isAppCheckErr = "app check" in rawErr.lowercase() || "403" in rawErr
                                        if (isAppCheckErr) {
                                            showApiKeyPanel = true
                                        }
                                        statusError = if (isAppCheckErr) {
                                            when (lang) {
                                                "en" -> "App Check blocked this standalone build. Paste your Google AI Studio API Key above and tap Save — it will work immediately!"
                                                "hi" -> "फ़ोन APK पर App Check ब्लॉक कर रहा है। ऊपर अपनी AI Studio API Key पेस्ट करके सेव करें, तुरंत काम करेगा!"
                                                else -> "ফোনের APK-তে Firebase App Check ব্লক করছে। উপরে আপনার Google AI Studio API Key পেস্ট করে সেভ করলেই সাথে সাথে অ্যাপ তৈরি হবে!"
                                            }
                                        } else {
                                            "Generation failed: $rawErr"
                                        }
                                        Toast.makeText(context, statusError, Toast.LENGTH_LONG).show()
                                    } finally {
                                        isBusy = false
                                    }
                                }
                            },
                            enabled = !isBusy && promptInput.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("studio_generate_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianDeep)
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(color = ObsidianDeep, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                            } else {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = when (selectedTab) {
                                        0 -> "Generate Interactive App"
                                        1 -> "Build Live Website"
                                        2 -> "Animate 3D Scene & Speak"
                                        else -> "Generate Long-Video & SEO Pack"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (!statusError.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CrimsonAlert.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, CrimsonAlert.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = statusError.orEmpty(),
                                    color = Color(0xFFFCA5A5),
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }

                // Tab 0 & 1: Live WebView Preview + Android APK Project ZIP Export (Tab 0) + HTML Export & Share
                if (selectedTab == 0 && generatedHtmlApp.isNotBlank()) {
                    StudioHtmlPreviewCard(
                        title = "Live Interactive App: $generatedAppTitle",
                        html = generatedHtmlApp,
                        fileName = "brsti_ai_app_${System.currentTimeMillis()}.html",
                        showAndroidApkProjectExport = true,
                        appTitle = generatedAppTitle
                    )
                }

                if (selectedTab == 1 && generatedWebsiteHtml.isNotBlank()) {
                    StudioHtmlPreviewCard(
                        title = "Live Website Preview & Hosting Export",
                        html = generatedWebsiteHtml,
                        fileName = "brsti_website_${System.currentTimeMillis()}.html",
                        showAndroidApkProjectExport = false,
                        appTitle = "Brsti Website"
                    )
                }

                // Tab 2: Live 3D Character Motion Stage + Export HD Studio Frame to Gallery
                if (selectedTab == 2) {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColors = listOf(Color(0xFFEC4899), ElectricViolet)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Live 3D Character Director Stage", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(290.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(Color(0xFF140B2D))
                                    .border(1.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(18.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                ZaraAnimatedCharacterStage(
                                    palette = resolveZaraHomePalette("pink"),
                                    customCharacterPath = null,
                                    voiceActive = true,
                                    isSpeaking = active3dActionSpeaking,
                                    isListening = false,
                                    isGenerating = isBusy,
                                    girlfriendMode = true,
                                    autonomousEnabled = true,
                                    languageCode = "hi",
                                    onToggleVoiceActive = {},
                                    onSpeakReaction = onSpeakDialogue,
                                    onStopSpeaking = { active3dActionSpeaking = false },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            if (generatedVideoScript.isNotBlank()) {
                                Text(generatedVideoScript, color = TextSecondary, fontSize = 12.5.sp)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        val line = generatedVideoScript.lines().firstOrNull { it.isNotBlank() }
                                            ?: "हाय! मैं बृष्टि एआई हूँ, आज हम कुछ कमाल का बनाने वाले हैं!"
                                        active3dActionSpeaking = true
                                        onSpeakDialogue(line)
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet)
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Play Scene")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val saved = saveHdThumbnailToGallery(
                                            context = context,
                                            title = promptInput.ifBlank { "Brsti Ai 3D Studio" },
                                            subtitle = "3D Character Scene Export"
                                        )
                                        Toast.makeText(
                                            context,
                                            if (saved) "Saved HD Scene to Pictures/BrstiStudio!" else "Could not save image.",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, EmeraldPulse)
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = null, tint = EmeraldPulse)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Save HD Frame", color = EmeraldPulse)
                                }
                            }
                        }
                    }
                }

                // Tab 3: YouTube Long-Video Script + HD 1280x720 Thumbnail Export + Social Share
                if (selectedTab == 3 && generatedMarketingPlan.isNotBlank()) {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColors = listOf(SolarAmber, Color(0xFFFF006E))
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("YouTube Long-Video & Marketing Pack", style = MaterialTheme.typography.titleMedium, color = SolarAmber)
                            Text(generatedMarketingPlan, color = TextPrimary, fontSize = 13.sp, lineHeight = 19.sp)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = {
                                        val ok = saveHdThumbnailToGallery(
                                            context = context,
                                            title = promptInput.ifBlank { "BRSTI AI VIRAL VIDEO" },
                                            subtitle = "1280x720 HD YouTube Thumbnail"
                                        )
                                        Toast.makeText(
                                            context,
                                            if (ok) "HD Thumbnail saved to Gallery (Pictures/BrstiStudio)!" else "Thumbnail save failed",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = SolarAmber, contentColor = ObsidianDeep)
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("HD Thumbnail", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, promptInput.ifBlank { "Brsti Ai Video Script" })
                                            putExtra(Intent.EXTRA_TEXT, generatedMarketingPlan)
                                        }
                                        context.startActivity(Intent.createChooser(share, "Share to YouTube / Social"))
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, NeonCyan)
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, tint = NeonCyan)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Share / Post", color = NeonCyan)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun StudioHtmlPreviewCard(
    title: String,
    html: String,
    fileName: String,
    showAndroidApkProjectExport: Boolean,
    appTitle: String
) {
    val context = LocalContext.current
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = NeonCyan)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp),
                shape = RoundedCornerShape(14.dp),
                color = ObsidianSurfaceElevated,
                border = BorderStroke(1.dp, ObsidianBorder)
            ) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            webViewClient = WebViewClient()
                            webChromeClient = WebChromeClient()
                            loadDataWithBaseURL("https://brsti-ai.local/", html, "text/html", "UTF-8", null)
                        }
                    },
                    update = { webView ->
                        webView.loadDataWithBaseURL("https://brsti-ai.local/", html, "text/html", "UTF-8", null)
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (showAndroidApkProjectExport) {
                Button(
                    onClick = {
                        val zipName = saveAndroidApkProjectZipToDownloads(
                            context = context,
                            appTitle = appTitle,
                            htmlContent = html
                        )
                        Toast.makeText(
                            context,
                            if (zipName != null) {
                                "Saved Android APK Studio & CI ZIP: Downloads/BrstiStudio/$zipName!"
                            } else {
                                "Android project export failed."
                            },
                            Toast.LENGTH_LONG
                        ).show()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("studio_export_apk_project_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = ObsidianDeep)
                ) {
                    Icon(Icons.Default.Android, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Export Android APK Project (.zip)", fontWeight = FontWeight.Bold)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        val saved = saveHtmlToDownloads(context, fileName, html)
                        Toast.makeText(
                            context,
                            if (saved) "Exported to Downloads/BrstiStudio/$fileName!" else "Export failed.",
                            Toast.LENGTH_LONG
                        ).show()
                    },
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPulse, contentColor = ObsidianDeep)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export HTML", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = {
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, fileName)
                            putExtra(Intent.EXTRA_TEXT, html)
                        }
                        context.startActivity(Intent.createChooser(share, "Export Code / Host"))
                    },
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NeonCyan)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, tint = NeonCyan)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share Code", color = NeonCyan)
                }
            }
        }
    }
}

private fun extractHtmlTitle(html: String, fallbackPrompt: String): String {
    val match = Regex("(?is)<title>(.*?)</title>").find(html)
    val raw = match?.groupValues?.getOrNull(1)?.trim().orEmpty()
    if (raw.isNotBlank() && raw.length <= 36) return raw
    return fallbackPrompt.trim().take(28).ifBlank { "Brsti Studio App" }
}

private fun saveAndroidApkProjectZipToDownloads(
    context: Context,
    appTitle: String,
    htmlContent: String
): String? {
    return try {
        val safeSlug = appTitle.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .ifBlank { "brsti_app" }
            .take(24)
        val pkgId = "com.brstistudio.$safeSlug"
        val escapedTitle = appTitle.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        val zipFileName = "${safeSlug}_android_apk_${System.currentTimeMillis()}.zip"

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            fun addEntry(path: String, content: String) {
                zos.putNextEntry(ZipEntry(path))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }

            addEntry(
                "settings.gradle.kts",
                """
                pluginManagement {
                    repositories {
                        google()
                        mavenCentral()
                        gradlePluginPortal()
                    }
                }
                dependencyResolutionManagement {
                    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
                    repositories {
                        google()
                        mavenCentral()
                    }
                }
                rootProject.name = "$escapedTitle"
                include(":app")
                """.trimIndent()
            )

            addEntry(
                "build.gradle.kts",
                """
                plugins {
                    id("com.android.application") version "8.7.3" apply false
                    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
                }
                """.trimIndent()
            )

            addEntry(
                "gradle.properties",
                """
                org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
                android.useAndroidX=true
                kotlin.code.style=official
                """.trimIndent()
            )

            addEntry(
                "app/build.gradle.kts",
                """
                plugins {
                    id("com.android.application")
                    id("org.jetbrains.kotlin.android")
                }
                android {
                    namespace = "$pkgId"
                    compileSdk = 35
                    defaultConfig {
                        applicationId = "$pkgId"
                        minSdk = 24
                        targetSdk = 35
                        versionCode = 1
                        versionName = "1.0"
                    }
                    buildTypes {
                        release {
                            isMinifyEnabled = false
                        }
                    }
                    compileOptions {
                        sourceCompatibility = JavaVersion.VERSION_17
                        targetCompatibility = JavaVersion.VERSION_17
                    }
                    kotlinOptions {
                        jvmTarget = "17"
                    }
                }
                dependencies {
                    implementation("androidx.core:core-ktx:1.15.0")
                    implementation("androidx.appcompat:appcompat:1.7.0")
                }
                """.trimIndent()
            )

            addEntry(
                "app/src/main/AndroidManifest.xml",
                """
                <?xml version="1.0" encoding="utf-8"?>
                <manifest xmlns:android="http://schemas.android.com/apk/res/android">
                    <uses-permission android:name="android.permission.INTERNET" />
                    <application
                        android:allowBackup="true"
                        android:label="@string/app_name"
                        android:theme="@android:style/Theme.Material.NoActionBar">
                        <activity
                            android:name=".MainActivity"
                            android:exported="true"
                            android:configChanges="orientation|screenSize|keyboardHidden">
                            <intent-filter>
                                <action android:name="android.intent.action.MAIN" />
                                <category android:name="android.intent.category.LAUNCHER" />
                            </intent-filter>
                        </activity>
                    </application>
                </manifest>
                """.trimIndent()
            )

            addEntry(
                "app/src/main/res/values/strings.xml",
                """
                <resources>
                    <string name="app_name">$escapedTitle</string>
                </resources>
                """.trimIndent()
            )

            addEntry(
                "app/src/main/java/${pkgId.replace('.', '/')}/MainActivity.kt",
                """
                package $pkgId

                import android.annotation.SuppressLint
                import android.app.Activity
                import android.os.Bundle
                import android.webkit.WebChromeClient
                import android.webkit.WebView
                import android.webkit.WebViewClient

                class MainActivity : Activity() {
                    private lateinit var webView: WebView

                    @SuppressLint("SetJavaScriptEnabled")
                    override fun onCreate(savedInstanceState: Bundle?) {
                        super.onCreate(savedInstanceState)
                        webView = WebView(this).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.allowFileAccess = true
                            webViewClient = WebViewClient()
                            webChromeClient = WebChromeClient()
                            loadUrl("file:///android_asset/index.html")
                        }
                        setContentView(webView)
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onBackPressed() {
                        if (::webView.isInitialized && webView.canGoBack()) {
                            webView.goBack()
                        } else {
                            super.onBackPressed()
                        }
                    }
                }
                """.trimIndent()
            )

            addEntry("app/src/main/assets/index.html", htmlContent)

            addEntry(
                ".github/workflows/build_apk.yml",
                """
                name: Build Android APK
                on: [push, workflow_dispatch]
                jobs:
                  build:
                    runs-on: ubuntu-latest
                    steps:
                      - uses: actions/checkout@v4
                      - uses: actions/setup-java@v4
                        with:
                          distribution: temurin
                          java-version: 17
                      - uses: gradle/actions/setup-gradle@v4
                        with:
                          gradle-version: 8.10.2
                      - name: Build Debug APK
                        run: gradle assembleDebug
                      - uses: actions/upload-artifact@v4
                        with:
                          name: ${safeSlug}-apk
                          path: app/build/outputs/apk/debug/*.apk
                """.trimIndent()
            )
        }

        val zipBytes = baos.toByteArray()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, zipFileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/zip")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/BrstiStudio")
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
            context.contentResolver.openOutputStream(uri)?.use { it.write(zipBytes) }
            zipFileName
        } else {
            val dir = java.io.File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "BrstiStudio").apply { mkdirs() }
            java.io.File(dir, zipFileName).writeBytes(zipBytes)
            zipFileName
        }
    } catch (_: Exception) {
        null
    }
}

private fun saveHtmlToDownloads(context: Context, fileName: String, html: String): Boolean {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "text/html")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/BrstiStudio")
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return false
            context.contentResolver.openOutputStream(uri)?.use { it.write(html.toByteArray(Charsets.UTF_8)) }
            true
        } else {
            val dir = java.io.File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "BrstiStudio").apply { mkdirs() }
            java.io.File(dir, fileName).writeText(html, Charsets.UTF_8)
            true
        }
    } catch (_: Exception) {
        false
    }
}

private fun saveHdThumbnailToGallery(context: Context, title: String, subtitle: String): Boolean {
    return try {
        val w = 1280
        val h = 720
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bmp)

        val bgPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(AndroidColor.parseColor("#120829"), AndroidColor.parseColor("#4C1D95"), AndroidColor.parseColor("#EC4899")),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Crisp Zara chest portrait on right side
        val portrait = android.graphics.BitmapFactory.decodeResource(context.resources, R.drawable.ic_zara_chest_portrait)
        if (portrait != null) {
            val scaled = Bitmap.createScaledBitmap(portrait, 560, 560, true)
            canvas.drawBitmap(scaled, 660f, 80f, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.WHITE
            textSize = 68f
            isFakeBoldText = true
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#38BDF8")
            textSize = 36f
            isFakeBoldText = true
        }
        val words = title.uppercase().take(48).chunked(18)
        words.forEachIndexed { idx, line ->
            canvas.drawText(line, 64f, 260f + idx * 84f, titlePaint)
        }
        canvas.drawText(subtitle, 64f, 590f, subPaint)

        val fileName = "brsti_thumb_${System.currentTimeMillis()}.png"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/BrstiStudio")
            }
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
        context.contentResolver.openOutputStream(uri)?.use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        bmp.recycle()
        true
    } catch (_: Exception) {
        false
    }
}
