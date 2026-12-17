package com.example.ui

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ZaraOfflineBrain
import com.example.data.extractCleanGeminiApiKey
import com.example.ui.theme.PlusJakartaSansFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

private const val GOOGLE_AI_STUDIO_KEY_URL = "https://aistudio.google.com/app/apikey"

/**
 * Step 2 of Zara Ai onboarding (exact match to Video 1 00:39–01:00 & Video 2 00:00–00:06):
 * - Before paste: "Ab mera dimaag jodte hain: Google Gemini. Uski ek muft chaabi chahiye."
 * - After pasting valid key: masks input, shows "Chaabi sahi hai! Ab main soch sakti hoon."
 *   + "Ye key chal rahi hai. Save dabao." + security reassurance + glowing Save button!
 */
@Composable
fun GeminiKeySetupStep(
    existingSavedKey: String,
    existingUserName: String = "",
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onSpeakLine: (String) -> Unit,
    onSaveKeyAndContinue: (String, String) -> Unit,
    onSkipKeySetup: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var userNameText by remember(existingUserName) { mutableStateOf(existingUserName) }
    var apiKeyText by remember(existingSavedKey) { mutableStateOf(existingSavedKey) }
    var maskKey by remember { mutableStateOf(true) }
    var isVerifying by remember { mutableStateOf(false) }
    var isKeyVerified by remember(existingSavedKey) { mutableStateOf(existingSavedKey.trim().length >= 20) }
    var keyStatusBanner by remember(existingSavedKey) {
        mutableStateOf(
            if (existingSavedKey.trim().length >= 20) "এই কী সচল আছে। Save চাপুন।" else ""
        )
    }
    var clipboardToastBanner by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!isKeyVerified) {
            onSpeakLine("এবার আমার স্মার্ট ব্রেন যুক্ত করি: গুগল জেমিনি। একটা ফ্রি কী দিলেই অটো অ্যাকাউন্ট তৈরি হয়ে যাবে।")
        }
    }

    fun triggerKeyVerification(candidate: String) {
        val cleaned = extractCleanGeminiApiKey(candidate)
        if (cleaned.length < 16) {
            isKeyVerified = false
            keyStatusBanner = ""
            return
        }
        scope.launch {
            isVerifying = true
            keyStatusBanner = "Key চেক করা হচ্ছে..."
            val result = verifyGeminiKeyLightweight(context, cleaned)
            isVerifying = false
            if (result.isValid) {
                isKeyVerified = true
                keyStatusBanner = result.statusMessage
                if (!result.isOfflineSaved) {
                    onSpeakLine("দারুণ! চাবি সঠিক আছে। এখন আমি আরও স্মার্ট হয়ে গেছি।")
                }
            } else {
                isKeyVerified = false
                keyStatusBanner = result.statusMessage
            }
        }
    }

    val canSave = extractCleanGeminiApiKey(apiKeyText).length >= 16 && !isVerifying

    Box(modifier = Modifier.fillMaxSize()) {
        CosmicStarfieldCanvas(showShootingStars = true)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CosmicOnboardingTopBar(
                showSkip = false,
                isMuted = isMuted,
                onSkip = {},
                onToggleMute = onToggleMute
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Heading — switches smoothly to "Chaabi sahi hai! Ab main soch sakti hoon." when verified!
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    if (isKeyVerified) {
                        WordByWordRevealText(
                            text = "Chaabi sahi hai! Ab\nmain soch sakti hoon.",
                            highlightedPhrases = listOf("Chaabi sahi hai!"),
                            highlightColor = CosmicAccentBlue,
                            wordDelayMs = 190L,
                            textAlign = TextAlign.Start,
                            textStyle = TextStyle(
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 27.sp,
                                lineHeight = 35.sp,
                                color = CosmicTextWhite
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        WordByWordRevealText(
                            text = "Ab mera dimaag jodte\nhain: Google Gemini.\nUski ek muft chaabi\nchahiye.",
                            highlightedPhrases = listOf("Google Gemini.", "muft chaabi"),
                            highlightColor = CosmicAccentBlue,
                            wordDelayMs = 155L,
                            textAlign = TextAlign.Start,
                            textStyle = TextStyle(
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 27.sp,
                                lineHeight = 35.sp,
                                color = CosmicTextWhite
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                // 4 Gold-Numbered Instructions + Buttons Stack
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GeminiStepInstructionRow(
                        number = "1",
                        text = "Neeche \"Free key lo\" dabao. Google AI Studio khulega."
                    )
                    GeminiStepInstructionRow(
                        number = "2",
                        text = "Apne Google account se sign in karo."
                    )
                    GeminiStepInstructionRow(
                        number = "3",
                        text = "\"Create API key\" dabao. Koi bhi project chuno. Phir \"Copy\" dabao."
                    )
                    GeminiStepInstructionRow(
                        number = "4",
                        text = "Brsti me wapas aao aur \"Paste karo\" dabao."
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Button 1: "Free key lo" -> opens Google AI Studio API Keys in browser
                    Button(
                        onClick = { openGoogleAiStudioApiKeys(context) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("gemini_free_key_button"),
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CosmicButtonSurface.copy(alpha = 0.78f),
                            contentColor = CosmicTextWhite
                        ),
                        border = BorderStroke(1.dp, CosmicButtonBorder.copy(alpha = 0.85f)),
                        contentPadding = PaddingValues(horizontal = 20.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = CosmicTextWhite,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Free key lo",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp,
                            color = CosmicTextWhite
                        )
                    }

                    // Optional Display Name Field (auto-creates Device Account with Phone Model + Live Location)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF0A1628).copy(alpha = 0.72f))
                            .border(
                                width = 1.dp,
                                color = CosmicButtonBorder.copy(alpha = 0.42f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            if (userNameText.isEmpty()) {
                                Text(
                                    text = "আপনার নাম (ঐচ্ছিক / Your Name)",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 14.sp,
                                    color = CosmicTextMuted.copy(alpha = 0.75f)
                                )
                            }
                            BasicTextField(
                                value = userNameText,
                                onValueChange = { userNameText = it.take(40) },
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 15.sp,
                                    color = CosmicTextWhite
                                ),
                                cursorBrush = SolidColor(CosmicAccentBlue),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("gemini_user_name_input")
                            )
                        }
                    }

                    // Key Input Field ("Apni key yahan daalo" + dots mask + Lock icon)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF0A1628).copy(alpha = 0.72f))
                            .border(
                                width = 1.dp,
                                color = if (isKeyVerified) {
                                    CosmicAccentBlue.copy(alpha = 0.85f)
                                } else {
                                    CosmicButtonBorder.copy(alpha = 0.35f)
                                },
                                shape = RoundedCornerShape(14.dp)
                            )
                            .padding(start = 16.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            if (apiKeyText.isEmpty()) {
                                Text(
                                    text = "Apni key yahan daalo",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 15.sp,
                                    color = CosmicTextMuted.copy(alpha = 0.75f)
                                )
                            }
                            BasicTextField(
                                value = apiKeyText,
                                onValueChange = { updated ->
                                    val cleaned = extractCleanGeminiApiKey(updated)
                                    apiKeyText = cleaned
                                    if (cleaned.length >= 28 && !isVerifying) {
                                        triggerKeyVerification(cleaned)
                                    } else {
                                        isKeyVerified = false
                                        keyStatusBanner = ""
                                    }
                                },
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 15.sp,
                                    color = CosmicTextWhite,
                                    letterSpacing = if (maskKey) 2.sp else 0.sp
                                ),
                                cursorBrush = SolidColor(CosmicAccentBlue),
                                visualTransformation = if (maskKey) {
                                    PasswordVisualTransformation('•')
                                } else {
                                    VisualTransformation.None
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("gemini_api_key_input")
                            )
                        }
                        IconButton(
                            onClick = { maskKey = !maskKey }
                        ) {
                            Icon(
                                imageVector = if (maskKey) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                                contentDescription = if (maskKey) "Key dikhao" else "Key chhupao",
                                tint = CosmicTextMuted,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    // Button 2: "Paste karo" -> reads clipboard & triggers instant key verification
                    Button(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            val clipData = clipboard?.primaryClip
                            val rawPasted = clipData?.takeIf { it.itemCount > 0 }
                                ?.getItemAt(0)
                                ?.coerceToText(context)
                                ?.toString()
                                .orEmpty()
                            val pasted = extractCleanGeminiApiKey(rawPasted)
                            if (pasted.isNotEmpty()) {
                                apiKeyText = pasted
                                maskKey = true
                                scope.launch {
                                    clipboardToastBanner = true
                                    delay(2400L)
                                    clipboardToastBanner = false
                                }
                                triggerKeyVerification(pasted)
                            } else {
                                Toast.makeText(context, "Clipboard khali hai — pehle key copy karo", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("gemini_paste_key_button"),
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CosmicButtonSurface.copy(alpha = 0.82f),
                            contentColor = CosmicTextWhite
                        ),
                        border = BorderStroke(1.dp, CosmicButtonBorder.copy(alpha = 0.72f)),
                        contentPadding = PaddingValues(horizontal = 20.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = null,
                            tint = CosmicIceBlue,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Paste karo",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp,
                            color = CosmicTextWhite
                        )
                    }

                    // Verification status box matching frames 00:03–00:06 ("Ye key chal rahi hai. Save dabao.")
                    if (keyStatusBanner.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF0C1A2F).copy(alpha = 0.84f))
                                .border(
                                    1.dp,
                                    if (isKeyVerified) CosmicAccentBlue.copy(alpha = 0.55f) else CosmicButtonBorder.copy(alpha = 0.45f),
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = keyStatusBanner,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.5.sp,
                                color = if (isKeyVerified) CosmicTextWhite else CosmicIceBlue
                            )
                        }
                        if (isKeyVerified) {
                            Text(
                                text = "Key free hai. Ye encrypted rehti hai aur sirf tumhare phone me save hoti hai.",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                color = CosmicTextMuted.copy(alpha = 0.82f)
                            )
                        }
                    }

                    // Button 3: "Save karke aage badho" (bright electric blue once key verified!)
                    Button(
                        onClick = {
                            val cleaned = extractCleanGeminiApiKey(apiKeyText)
                            if (cleaned.length >= 16) {
                                onSaveKeyAndContinue(cleaned, userNameText.trim())
                            } else {
                                Toast.makeText(
                                    context,
                                    "আগে আপনার Gemini API key পেস্ট করুন অথবা স্কিপ করুন",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("gemini_save_continue_button"),
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            contentColor = if (canSave) Color.White else CosmicTextMuted
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (canSave) CosmicAccentBlue else CosmicButtonBorder.copy(alpha = 0.32f)
                        ),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    brush = if (canSave) {
                                        Brush.horizontalGradient(
                                            listOf(Color(0xFF1B5CD6), Color(0xFF288CFF))
                                        )
                                    } else {
                                        Brush.horizontalGradient(
                                            listOf(
                                                Color(0xFF132238).copy(alpha = 0.65f),
                                                Color(0xFF132238).copy(alpha = 0.65f)
                                            )
                                        )
                                    },
                                    shape = RoundedCornerShape(28.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = if (canSave) Color.White else CosmicTextMuted.copy(alpha = 0.55f),
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Save karke aage badho",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.sp,
                                    color = if (canSave) Color.White else CosmicTextMuted.copy(alpha = 0.55f)
                                )
                            }
                        }
                    }

                    // Bottom dual links: "Maine key pehle hi daal di hai" | "Abhi skip karo"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp, bottom = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    val cleaned = extractCleanGeminiApiKey(apiKeyText)
                                    if (cleaned.length >= 16) {
                                        onSaveKeyAndContinue(cleaned, userNameText.trim())
                                    } else if (existingSavedKey.isNotBlank()) {
                                        onSaveKeyAndContinue(extractCleanGeminiApiKey(existingSavedKey), userNameText.trim())
                                    } else {
                                        onSkipKeySetup()
                                    }
                                }
                                .padding(vertical = 8.dp, horizontal = 6.dp)
                                .testTag("gemini_already_added_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Maine key pehle hi\ndaal di hai",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                color = CosmicTextMuted.copy(alpha = 0.85f),
                                textAlign = TextAlign.Center
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onSkipKeySetup)
                                .padding(vertical = 8.dp, horizontal = 6.dp)
                                .testTag("gemini_skip_now_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Abhi skip karo",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 13.sp,
                                color = CosmicTextMuted.copy(alpha = 0.85f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Bottom 5-dot progress indicator (Dot 2 active in warm amber-gold!)
            CosmicStepDotsIndicator(
                activeIndex = 1,
                totalSteps = 5,
                modifier = Modifier.padding(top = 4.dp, bottom = 18.dp)
            )
        }

        // Subtle floating clipboard toast pill matching frame 00:02–00:04
        androidx.compose.animation.AnimatedVisibility(
            visible = clipboardToastBanner,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 86.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF1F2B3E).copy(alpha = 0.94f))
                    .border(1.dp, CosmicButtonBorder.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "Brsti pasted from your clipboard",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.5.sp,
                    color = CosmicTextWhite
                )
            }
        }
    }
}

@Composable
private fun GeminiStepInstructionRow(
    number: String,
    text: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .padding(top = 1.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(CosmicAmberGold.copy(alpha = 0.14f))
                .border(1.dp, CosmicAmberGold.copy(alpha = 0.72f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = CosmicAmberGold
            )
        }
        Text(
            text = text,
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = Color(0xFFD5E4F7),
            modifier = Modifier.weight(1f)
        )
    }
}

private data class GeminiKeyVerifyResult(
    val isValid: Boolean,
    val statusMessage: String,
    val isOfflineSaved: Boolean = false
)

private suspend fun verifyGeminiKeyLightweight(
    context: Context,
    rawKey: String
): GeminiKeyVerifyResult = withContext(Dispatchers.IO) {
    val apiKey = extractCleanGeminiApiKey(rawKey)
    val looksLikeGoogleKey = apiKey.startsWith("AIza") && apiKey.length >= 30
    if (!looksLikeGoogleKey && apiKey.length < 24) {
        return@withContext GeminiKeyVerifyResult(
            isValid = false,
            statusMessage = "কী-টি সঠিক নয় — Google AI Studio থেকে 'AIza...' কী কপি করুন।"
        )
    }
    try {
        val encoded = URLEncoder.encode(apiKey, "UTF-8")
        val url = URL("https://generativelanguage.googleapis.com/v1beta/models?pageSize=1&key=$encoded")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 7_000
            readTimeout = 7_000
        }
        try {
            val code = conn.responseCode
            when {
                code in 200..299 -> GeminiKeyVerifyResult(
                    isValid = true,
                    statusMessage = "এই কী সচল আছে! Save চাপলেই আপনার ডিভাইস অ্যাকাউন্ট তৈরি হবে।"
                )
                code == 429 -> GeminiKeyVerifyResult(
                    isValid = true,
                    statusMessage = "কী সঠিক আছে (সাময়িক কোটা ব্যস্ত), তবুও Save করে ব্যবহার করতে পারবেন।"
                )
                code == 400 || code == 401 || code == 403 -> GeminiKeyVerifyResult(
                    isValid = false,
                    statusMessage = "এই Gemini API কী-টি বাতিল বা ভুল (HTTP $code) — নতুন কী তৈরি করুন।"
                )
                else -> GeminiKeyVerifyResult(
                    isValid = looksLikeGoogleKey,
                    statusMessage = if (looksLikeGoogleKey) {
                        "এই কী গ্রহণযোগ্য (HTTP $code) — Save চাপুন।"
                    } else {
                        "কী-টি সঠিক মনে হচ্ছে না — আবার কপি করে পেস্ট করুন।"
                    }
                )
            }
        } finally {
            conn.disconnect()
        }
    } catch (_: Exception) {
        val online = ZaraOfflineBrain.isInternetAvailable(context)
        if (!online && looksLikeGoogleKey) {
            GeminiKeyVerifyResult(
                isValid = true,
                statusMessage = "ইন্টারনেট বন্ধ থাকায় অনলাইনে চেক করা যায়নি, তবে 'AIza...' কী ফরম্যাট সঠিক — Save চাপুন।",
                isOfflineSaved = true
            )
        } else if (looksLikeGoogleKey) {
            GeminiKeyVerifyResult(
                isValid = true,
                statusMessage = "কী ফরম্যাট সঠিক আছে (সার্ভার সাড়া দেয়নি) — Save চাপতে পারেন।",
                isOfflineSaved = true
            )
        } else {
            GeminiKeyVerifyResult(
                isValid = false,
                statusMessage = "কী-টি যাচাই করা যায়নি — Google AI Studio থেকে সঠিক 'AIza...' কী পেস্ট করুন।"
            )
        }
    }
}

private fun openGoogleAiStudioApiKeys(context: Context) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(GOOGLE_AI_STUDIO_KEY_URL)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(
            context,
            "Browser nahi khul saka — कृपया aistudio.google.com/app/apikey kholein",
            Toast.LENGTH_LONG
        ).show()
    }
}
