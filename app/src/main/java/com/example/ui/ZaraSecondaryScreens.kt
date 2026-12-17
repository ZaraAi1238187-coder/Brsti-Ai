package com.example.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppConfig
import com.example.data.ZaraDeviceCommandHelper
import com.example.service.ZaraPhoneControlAccessibilityService
import com.example.ui.theme.PlusJakartaSansFontFamily
import kotlinx.coroutines.delay

/**
 * Exact Limit-Reached Popup matching user's Screenshot 1:
 * "Today's free minutes are used up" + Zara license card +
 * "Mere paas license key hai" + "License kharido" + "Support se baat karo" + "Dobara try karo"
 * Speaks voice alert automatically when shown!
 */
@Composable
fun DailyLimitReachedPopup(
    palette: ZaraHomePalette,
    appConfig: AppConfig,
    uiLanguage: String = "bn",
    onHaveLicenseKey: () -> Unit,
    onBuyLicenseWebsite: () -> Unit,
    onContactSupport: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    onSpeakLimitReached: () -> Unit,
    onSecretAdminTriggered: () -> Unit
) {
    val context = LocalContext.current
    val lang = uiLanguage.lowercase()
    var visible by remember { mutableStateOf(false) }
    var secretTapCount by remember { mutableIntStateOf(0) }
    var lastTapMs by remember { mutableLongStateOf(0L) }

    val parsedPerks = remember(appConfig.licensePerksText, lang) {
        val raw = appConfig.licensePerksText
            .split("\n", "|")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (raw.isNotEmpty()) raw else when (lang) {
            "en" -> listOf(
                "Unlimited talk. No daily limit.",
                "Every tool Brsti has.",
                "Games with Brsti & more female voices."
            )
            "hi" -> listOf(
                "अनलिमिटेड बात। कोई दैनिक सीमा नहीं।",
                "बृष्टि के सभी स्मार्ट टूल्स।",
                "बृष्टि के साथ गेम्स और ज़्यादा लड़की की आवाज़ें।"
            )
            else -> listOf(
                "আনলিমিটেড কথা। কোনো দৈনিক সীমা নেই।",
                "বৃষ্টির সব স্মার্ট টুলস।",
                "বৃষ্টির সাথে গেমস এবং সব মিষ্টি মেয়ে কণ্ঠ।"
            )
        }
    }

    LaunchedEffect(Unit) {
        visible = true
        onSpeakLimitReached()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB80E1320))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(260)) + scaleIn(
                initialScale = 0.88f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
            )
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .shadow(24.dp, RoundedCornerShape(30.dp), spotColor = palette.primaryAccent.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(30.dp),
                color = palette.bgTop,
                border = BorderStroke(1.5.dp, palette.borderLight)
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 22.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header row: Pink Warning Circle + Admin-Editable Bold Title + Close Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFDE2E8))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    // Subtle 7-tap rescue trigger on warning icon for Admin
                                    val now = System.currentTimeMillis()
                                    secretTapCount = if (now - lastTapMs > 3800L) 1 else secretTapCount + 1
                                    lastTapMs = now
                                    if (secretTapCount >= 7) {
                                        secretTapCount = 0
                                        onSecretAdminTriggered()
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Warning,
                                contentDescription = "Limit reached",
                                tint = Color(0xFFE11D48),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            text = appConfig.limitPopupTitle.ifBlank {
                                when (lang) {
                                    "en" -> "Today's free minutes are used up"
                                    "hi" -> "आज के फ्री मिनट समाप्त हो गए हैं"
                                    else -> "আজকের ফ্রি মিনিট শেষ হয়ে গেছে"
                                }
                            },
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.5.sp,
                            lineHeight = 24.sp,
                            color = palette.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(palette.surfaceSoftTint)
                                .testTag("limit_popup_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close popup",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Text(
                        text = appConfig.limitPopupMessage.ifBlank {
                            when (lang) {
                                "en" -> "Today's free minutes are used up. Talk again tomorrow, or activate a license for unlimited access right now."
                                "hi" -> "आज के फ्री मिनट खत्म हो गए। कल फिर बात करते हैं, या अभी अनलिमिटेड बात के लिए लाइसेंस एक्टिवेट करें।"
                                else -> "আজকের ফ্রি মিনিট শেষ হয়ে গেছে। কাল আবার কথা হবে, অথবা এখনই আনলিমিটেড কথা বলার জন্য লাইসেন্স অ্যাক্টিভেট করুন।"
                            }
                        },
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        color = palette.textSecondary
                    )

                    // Inner White License Feature Card (Admin-Editable Price + Discount Badge + Perks)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.dp, palette.borderLight)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = when (lang) {
                                        "en" -> "Brsti license"
                                        "hi" -> "बृष्टि लाइसेंस"
                                        else -> "বৃষ্টি লাইসেন্স"
                                    },
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = palette.textSecondary
                                )
                                if (appConfig.licenseDiscountText.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xFFFFE4E6),
                                        border = BorderStroke(1.dp, Color(0xFFFB7185))
                                    ) {
                                        Text(
                                            text = appConfig.licenseDiscountText,
                                            fontFamily = PlusJakartaSansFontFamily,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 11.sp,
                                            color = Color(0xFFBE123C),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = appConfig.licensePriceText.ifBlank { "₹999" },
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 30.sp,
                                color = palette.textPrimary
                            )
                            Text(
                                text = appConfig.licenseSubtitle.ifBlank {
                                    when (lang) {
                                        "en" -> "One-time payment. Yours for life."
                                        "hi" -> "एक बार पेमेंट, हमेशा के लिए अनलिमिटेड।"
                                        else -> "একবার পেমেন্ট করুন, সবসময়ের জন্য আনলিমিটেড।"
                                    }
                                },
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp,
                                color = palette.textPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            parsedPerks.forEach { perk ->
                                LicensePerkRow(perk, palette)
                            }
                        }
                    }

                    // Primary Gradient Button: Have License Key
                    Button(
                        onClick = onHaveLicenseKey,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("limit_popup_have_key_button"),
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(palette.secondaryGlow, palette.primaryAccent, palette.primaryAccentDeep)
                                    ),
                                    shape = RoundedCornerShape(20.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Key, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                                Text(
                                    text = when (lang) {
                                        "en" -> "I have a license key"
                                        "hi" -> "मेरे पास लाइसेंस की है"
                                        else -> "আমার কাছে লাইসেন্স কি আছে"
                                    },
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // Secondary Elevated White Button: Buy License (Respects Admin websiteConnected!)
                    Surface(
                        onClick = {
                            if (appConfig.websiteConnected) {
                                onBuyLicenseWebsite()
                            } else {
                                val offlineToast = when (lang) {
                                    "en" -> "Website is currently disconnected by Admin. Please contact support."
                                    "hi" -> "वेबसाइट अभी एडमिन द्वारा बंद है। कृपया सपोर्ट से संपर्क करें।"
                                    else -> "ওয়েবসাইট এখন অ্যাডমিন কর্তৃক বন্ধ আছে। সাপোর্টে যোগাযোগ করুন।"
                                }
                                Toast.makeText(context, offlineToast, Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .shadow(10.dp, RoundedCornerShape(20.dp), spotColor = palette.shadowTint)
                            .testTag("limit_popup_buy_license_button"),
                        shape = RoundedCornerShape(20.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.2.dp, palette.borderLight)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = if (appConfig.websiteConnected) palette.primaryAccent else palette.textMuted,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (appConfig.websiteConnected) {
                                    when (lang) {
                                        "en" -> "Buy license"
                                        "hi" -> "लाइसेंस खरीदें"
                                        else -> "লাইসেন্স কিনুন"
                                    }
                                } else {
                                    when (lang) {
                                        "en" -> "Website offline"
                                        "hi" -> "वेबसाइट ऑफ़लाइन"
                                        else -> "ওয়েবসাইট অফলাইন"
                                    }
                                },
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = if (appConfig.websiteConnected) palette.textPrimary else palette.textMuted
                            )
                        }
                    }

                    Text(
                        text = when (lang) {
                            "en" -> "Pay from any phone or computer to get a 6-digit license key, then enter it here."
                            "hi" -> "किसी भी फ़ोन या कंप्यूटर से पेमेंट करके 6-अंकों का लाइसेंस कोड पाएं और यहाँ डालें।"
                            else -> "যেকোনো ফোন বা কম্পিউটার থেকে পেমেন্ট করে ৬-ডিজিটের লাইসেন্স কোড নিন ও এখানে বসান।"
                        },
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        color = palette.textSecondary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onContactSupport,
                            modifier = Modifier.testTag("limit_popup_support_button")
                        ) {
                            Text(
                                text = when (lang) {
                                    "en" -> "Contact support"
                                    "hi" -> "सपोर्ट से बात करें"
                                    else -> "সাপোর্টে কথা বলুন"
                                },
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = palette.textSecondary
                            )
                        }
                        TextButton(
                            onClick = onRetry,
                            modifier = Modifier.testTag("limit_popup_retry_button")
                        ) {
                            Text(
                                text = when (lang) {
                                    "en" -> "Try again"
                                    "hi" -> "दोबारा कोशिश करें"
                                    else -> "আবার চেষ্টা করুন"
                                },
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Color(0xFFE11D48)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LicensePerkRow(text: String, palette: ZaraHomePalette) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            tint = Color(0xFF16A34A),
            modifier = Modifier.size(17.dp)
        )
        Text(
            text = text,
            fontFamily = PlusJakartaSansFontFamily,
            fontSize = 13.5.sp,
            color = palette.textPrimary
        )
    }
}

/**
 * Full-screen Server Shutdown / Maintenance Popup triggered globally from Admin Panel.
 * Includes a discreet 7-tap rescue trigger on the version text so Admin can unlock & restore server.
 */
@Composable
fun ServerShutdownScreen(
    palette: ZaraHomePalette,
    message: String,
    telegramUrl: String,
    whatsappUrl: String,
    uiLanguage: String = "bn",
    onSecretAdminTriggered: () -> Unit
) {
    val context = LocalContext.current
    val lang = uiLanguage.lowercase()
    var secretTapCount by remember { mutableIntStateOf(0) }
    var lastTapMs by remember { mutableLongStateOf(0L) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0E0B1A), Color(0xFF1B1230), Color(0xFF0B0A14))))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFF1A152B),
            border = BorderStroke(1.5.dp, Color(0xFFEC4899).copy(alpha = 0.65f))
        ) {
            Column(
                modifier = Modifier.padding(26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEC4899).copy(alpha = 0.16f))
                        .border(2.dp, Color(0xFFEC4899), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudOff,
                        contentDescription = "Server down",
                        tint = Color(0xFFFF6B9E),
                        modifier = Modifier.size(38.dp)
                    )
                }

                Text(
                    text = when (lang) {
                        "en" -> "Server Temporarily Down"
                        "hi" -> "सर्वर अस्थायी रूप से बंद है"
                        else -> "সার্ভার সাময়িকভাবে বন্ধ"
                    },
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = message.ifBlank {
                        when (lang) {
                            "en" -> "Brsti Ai server is temporarily paused for maintenance. Please try again shortly."
                            "hi" -> "Brsti Ai सर्वर अभी मेंटेनेंस के लिए अस्थायी रूप से बंद है। कृपया थोड़ी देर बाद फिर कोशिश करें।"
                            else -> "Brsti Ai সার্ভার এখন মেইনটেন্যান্সের জন্য সাময়িকভাবে বন্ধ আছে। অনুগ্রহ করে কিছুক্ষণ পর আবার চেষ্টা করুন।"
                        }
                    },
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 14.5.sp,
                    lineHeight = 22.sp,
                    color = Color(0xFFD6CBE6),
                    textAlign = TextAlign.Center
                )

                if (telegramUrl.isNotBlank() || whatsappUrl.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (telegramUrl.isNotBlank()) {
                            Button(
                                onClick = { openExternalWebsite(context, telegramUrl, uiLanguage) },
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF229ED9))
                            ) {
                                Text("Telegram", color = Color.White, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        if (whatsappUrl.isNotBlank()) {
                            Button(
                                onClick = { openExternalWebsite(context, whatsappUrl, uiLanguage) },
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366))
                            ) {
                                Text("WhatsApp", color = Color.White, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "v5.3.0 · Brsti Ai",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 11.5.sp,
                    color = Color(0xFF7B6B95),
                    modifier = Modifier
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            val now = System.currentTimeMillis()
                            secretTapCount = if (now - lastTapMs > 3800L) 1 else secretTapCount + 1
                            lastTapMs = now
                            if (secretTapCount >= 7) {
                                secretTapCount = 0
                                onSecretAdminTriggered()
                            }
                        }
                        .padding(vertical = 6.dp)
                        .testTag("shutdown_version_footer")
                )
            }
        }
    }
}

@Composable
fun FeatureLockedScreen(
    palette: ZaraHomePalette,
    featureTitle: String,
    uiLanguage: String = "bn",
    onActivateLicense: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val lang = uiLanguage.lowercase()
    val bgBrush = Brush.verticalGradient(listOf(palette.bgTop, palette.bgMid, palette.bgBottom))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SecondaryTopHeader(palette = palette, title = featureTitle, onBack = onBack)

        Spacer(modifier = Modifier.weight(1f))

        Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = "Locked",
            tint = palette.primaryAccent,
            modifier = Modifier.size(56.dp)
        )
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = when (lang) {
                "en" -> "$featureTitle — Locked"
                "hi" -> "$featureTitle — लॉक है"
                else -> "$featureTitle — লক করা আছে"
            },
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 21.sp,
            color = palette.textPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = when (lang) {
                "en" -> "This Pro feature unlocks with a license key. Free mode includes daily free voice minutes."
                "hi" -> "यह प्रो फ़ीचर लाइसेंस की से खुलता है। फ्री मोड में रोज़ कुछ मिनट की वॉइस चैट मिलती है।"
                else -> "এই প্রো ফিচারটি লাইসেন্স কোড দিয়ে আনলক হয়। ফ্রি মোডে প্রতিদিন সীমিত সময় কথা বলা যায়।"
            },
            fontFamily = PlusJakartaSansFontFamily,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = palette.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 18.dp)
        )
        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onActivateLicense,
            modifier = Modifier
                .height(52.dp)
                .shadow(12.dp, RoundedCornerShape(22.dp), spotColor = palette.primaryAccent)
                .testTag("feature_locked_activate_button"),
            shape = RoundedCornerShape(22.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            contentPadding = PaddingValues(0.dp)
        ) {
            Box(
                modifier = Modifier
                    .background(
                        Brush.horizontalGradient(listOf(palette.secondaryGlow, palette.primaryAccent)),
                        shape = RoundedCornerShape(22.dp)
                    )
                    .padding(horizontal = 28.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = when (lang) {
                        "en" -> "Activate License"
                        "hi" -> "लाइसेंस एक्टिवेट करें"
                        else -> "লাইসেন্স অ্যাক্টিভেট করুন"
                    },
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Color.White
                )
            }
        }

        Spacer(modifier = Modifier.weight(1.2f))
    }
}

@Composable
fun ZaraAboutScreen(
    palette: ZaraHomePalette,
    appConfig: AppConfig,
    uiLanguage: String = "bn",
    onReplayIntro: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onSecretAdminTriggered: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val lang = uiLanguage.lowercase()
    var secretTapCount by remember { mutableIntStateOf(0) }
    var lastTapMs by remember { mutableLongStateOf(0L) }
    var visibleCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        for (i in 1..4) {
            visibleCount = i
            delay(75L)
        }
    }

    val bgBrush = Brush.verticalGradient(listOf(palette.bgTop, palette.bgMid, palette.bgBottom))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SecondaryTopHeader(
            palette = palette,
            title = when (lang) {
                "en" -> "About"
                "hi" -> "ऐप के बारे में"
                else -> "অ্যাপ সম্পর্কে"
            },
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(modifier = Modifier.height(6.dp))

            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                tint = palette.primaryAccent,
                modifier = Modifier.size(48.dp)
            )

            Text(
                text = "B r s t i",
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 34.sp,
                letterSpacing = 6.sp,
                color = palette.textPrimary
            )

            Text(
                text = appConfig.aboutTagline.ifBlank {
                    when (lang) {
                        "en" -> "Your sweet AI companion right on your phone"
                        "hi" -> "तुम्हारी प्यारी AI साथी, हमेशा तुम्हारे फ़ोन पर"
                        else -> "আপনার ফোনের মিষ্টি AI সঙ্গী"
                    }
                },
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 14.5.sp,
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = when (lang) {
                    "en" -> "Created by"
                    "hi" -> "निर्माता"
                    else -> "তৈরি করেছেন"
                },
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 13.sp,
                color = palette.textMuted
            )
            Text(
                text = appConfig.ownerName.ifBlank { "Brsti Ai Official" },
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = palette.primaryAccent,
                textAlign = TextAlign.Center
            )

            Text(
                text = appConfig.aboutDescription.ifBlank {
                    when (lang) {
                        "en" -> "Brsti talks with you in a sweet female voice, remembers your wishes, and helps run your entire phone hands-free."
                        "hi" -> "बृष्टि तुमसे प्यारी लड़की की आवाज़ में बात करती है, तुम्हारा ख़याल रखती है और तुम्हारा पूरा फ़ोन हैंड्स-फ़्री चलाती है।"
                        else -> "বৃষ্টি মিষ্টি মেয়েলি কণ্ঠে আপনার সাথে কথা বলে, আপনার খেয়াল রাখে এবং পুরো ফোন হ্যান্ডস-ফ্রি চালাতে সাহায্য করে।"
                    }
                },
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 14.sp,
                lineHeight = 21.sp,
                color = palette.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 10.dp)
            )

            // Admin-editable Telegram & WhatsApp Owner Contact Buttons
            if (appConfig.telegramUrl.isNotBlank() || appConfig.whatsappUrl.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (appConfig.telegramUrl.isNotBlank()) {
                        Button(
                            onClick = { openExternalWebsite(context, appConfig.telegramUrl, uiLanguage) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("about_telegram_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF229ED9))
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Telegram", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                    if (appConfig.whatsappUrl.isNotBlank()) {
                        Button(
                            onClick = { openExternalWebsite(context, appConfig.whatsappUrl, uiLanguage) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("about_whatsapp_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366))
                        ) {
                            Icon(Icons.Rounded.Chat, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("WhatsApp", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            StaggeredItem(visible = visibleCount >= 1) {
                AboutMenuCard(
                    palette = palette,
                    icon = Icons.Outlined.Language,
                    title = when (lang) {
                        "en" -> "App & Voice Language"
                        "hi" -> "ऐप और आवाज़ की भाषा"
                        else -> "অ্যাপ ও ভয়েসের ভাষা"
                    },
                    subtitle = when (lang) {
                        "en" -> "Supports Bangla, English & Hindi everywhere"
                        "hi" -> "हिंदी, বাংলা और English हर जगह उपलब्ध है"
                        else -> "বাংলা, English এবং हिंदी — সব জায়গায় কাজ করে"
                    },
                    onClick = {
                        val msg = when (lang) {
                            "en" -> "Change App & Voice language anytime in Settings!"
                            "hi" -> "सेटिंग्स से आप कभी भी ऐप व आवाज़ की भाषा बदल सकते हैं!"
                            else -> "সেটিংস থেকে যেকোনো সময় অ্যাপ ও ভয়েসের ভাষা পরিবর্তন করতে পারবেন!"
                        }
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                )
            }
            StaggeredItem(visible = visibleCount >= 2) {
                AboutMenuCard(
                    palette = palette,
                    icon = Icons.Rounded.Movie,
                    title = when (lang) {
                        "en" -> "Replay Intro Film"
                        "hi" -> "इंट्रो फ़िल्म दोबारा देखें"
                        else -> "ইন্ট্রো ফিল্ম আবার দেখুন"
                    },
                    subtitle = when (lang) {
                        "en" -> "Watch the opening awakening experience with sound"
                        "hi" -> "शुरुआत वाला एनिमेटेड इंट्रो म्यूज़िक के साथ देखें"
                        else -> "শুরুর অ্যানিমেটেড ইন্ট্রো মিউজিকসহ দেখুন"
                    },
                    onClick = onReplayIntro
                )
            }
            StaggeredItem(visible = visibleCount >= 3) {
                AboutMenuCard(
                    palette = palette,
                    icon = Icons.Outlined.Description,
                    title = when (lang) {
                        "en" -> "Privacy & Open-Source Licences"
                        "hi" -> "प्राइवेसी और लाइसेंस"
                        else -> "প্রাইভেসি পলিসি ও লাইসেন্স"
                    },
                    subtitle = when (lang) {
                        "en" -> "Brsti Ai data safety & licence details"
                        "hi" -> "Brsti Ai की सुरक्षा व प्राइवेसी जानकारी"
                        else -> "Brsti Ai সুরক্ষা ও প্রাইভেসি বিস্তারিত"
                    },
                    onClick = onOpenPrivacy
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Footer with discreet 7-tap Secret Admin trigger
            Text(
                text = "v5.3.0 • Powered by Brsti Ai",
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 12.sp,
                color = palette.textMuted,
                modifier = Modifier
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        val now = System.currentTimeMillis()
                        secretTapCount = if (now - lastTapMs > 3800L) 1 else secretTapCount + 1
                        lastTapMs = now
                        if (secretTapCount >= 7) {
                            secretTapCount = 0
                            onSecretAdminTriggered()
                        }
                    }
                    .padding(vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun AboutMenuCard(
    palette: ZaraHomePalette,
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    NeumorphicCard(
        palette = palette,
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.surfaceSoftTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = palette.primaryAccent, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.5.sp,
                    color = palette.textPrimary
                )
                Text(
                    text = subtitle,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 12.5.sp,
                    color = palette.textSecondary
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = palette.textMuted
            )
        }
    }
}

@Composable
fun ZaraPrivacyPolicyScreen(
    palette: ZaraHomePalette,
    appConfig: AppConfig,
    uiLanguage: String = "bn",
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val lang = uiLanguage.lowercase()
    val bgBrush = Brush.verticalGradient(listOf(palette.bgTop, palette.bgMid, palette.bgBottom))
    val sections = remember(lang) {
        when (lang) {
            "en" -> listOf(
                "Data on your device" to "Brsti keeps your personal preferences, saved memories, voice preset, and chat context safely on your phone.",
                "Your personal Gemini API key" to "If you paste your own Gemini API key, it stays securely on your device and connects directly to Google's Gemini API.",
                "Voice & screen input" to "Microphone audio and screen frames are processed only to generate Brsti's response and are never stored as raw audio files.",
                "Notifications & calls" to "Notification reading and call screening work strictly when you grant system permissions.",
                "No ads or hidden trackers" to "Brsti Ai does not show third-party ads or sell your personal data.",
                "Full control" to "You can clear chat history, erase memories, or revoke any permission in Settings anytime."
            )
            "hi" -> listOf(
                "आपके फ़ोन पर डेटा सुरक्षा" to "बृष्टि आपकी सेटिंग्स, यादें, आवाज़ की पसंद और चैट हिस्ट्री आपके फ़ोन पर सुरक्षित रखती है।",
                "आपकी पर्सनल Gemini API Key" to "आपकी Gemini Key सुरक्षित स्टोरेज में रहती है और सीधे Google Gemini API से जुड़ने के लिए उपयोग होती है।",
                "वॉइस और स्क्रीन डेटा" to "माइक की आवाज़ केवल जवाब बनाने के लिए प्रोसेस होती है और कोई ऑडियो रिकॉर्डिंग स्टोर नहीं की जाती।",
                "नोटिफ़िकेशन व कॉल" to "कॉल स्क्रीनर और नोटिफ़िकेशन रीडर केवल आपकी अनुमति देने पर ही काम करते हैं।",
                "कोई विज्ञापन नहीं" to "इस ऐप में कोई अनावश्यक विज्ञापन या छिपे ट्रैकर नहीं हैं।",
                "पूरा कंट्रोल" to "आप कभी भी चैट साफ़ कर सकते हैं, यादें हटा सकते हैं या कोई भी अनुमति बंद कर सकते हैं।"
            )
            else -> listOf(
                "আপনার ডিভাইসে ডেটা সুরক্ষা" to "বৃষ্টি আপনার সেটিংস, স্মৃতি, নির্বাচিত ভয়েস এবং চ্যাট আপনার ফোনে নিরাপদভাবে সংরক্ষণ করে।",
                "আপনার নিজস্ব Gemini API Key" to "আপনার পেস্ট করা Gemini API Key ডিভাইসে নিরাপদে থাকে এবং সরাসরি Google Gemini API-তে সংযুক্ত হয়।",
                "ভয়েস ও স্ক্রিন ডেটা" to "মাইক্রোফোনের কথা কেবল বৃষ্টির উত্তর তৈরিতে ব্যবহৃত হয়; কোনো অডিও রেকর্ডিং সেভ করা হয় না।",
                "নোটিফিকেশন ও কল" to "কল স্ক্রিনার ও নোটিফিকেশন রিডার কেবল আপনার অনুমতির পরই কাজ করে।",
                "কোনো বিজ্ঞাপন নেই" to "এই অ্যাপে কোনো বিরক্তিকর বিজ্ঞাপন বা লুকানো ট্র্যাকার নেই।",
                "সম্পূর্ণ নিয়ন্ত্রণ" to "আপনি যেকোনো সময় চ্যাট মুছতে, স্মৃতি ডিলিট করতে বা সেটিংস থেকে অনুমতি বাতিল করতে পারবেন।"
            )
        }
    }

    val headerTitle = when (lang) {
        "en" -> "Privacy Policy"
        "hi" -> "प्राइवेसी पॉलिसी"
        else -> "প্রাইভেসি পলিসি"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp)
    ) {
        SecondaryTopHeader(palette = palette, title = headerTitle, onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 580.dp)
                .align(Alignment.CenterHorizontally)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = headerTitle,
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 23.sp,
                color = palette.textPrimary
            )
            Text(
                text = when (lang) {
                    "en" -> "Last updated: Dec 2026"
                    "hi" -> "अंतिम अपडेट: दिसंबर 2026"
                    else -> "সর্বশেষ আপডেট: ডিসেম্বর ২০২৬"
                },
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 13.sp,
                color = palette.textSecondary
            )

            sections.forEach { (heading, body) ->
                NeumorphicCard(
                    palette = palette,
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = heading,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = palette.primaryAccent
                        )
                        Text(
                            text = body,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 13.8.sp,
                            lineHeight = 20.5.sp,
                            color = palette.textPrimary
                        )
                    }
                }
            }

            Text(
                text = appConfig.privacyContactText.ifBlank {
                    when (lang) {
                        "en" -> "Questions? Contact Brsti Ai support."
                        "hi" -> "कोई सवाल? Brsti Ai सपोर्ट से संपर्क करें।"
                        else -> "কোনো প্রশ্ন থাকলে Brsti Ai সাপোর্টে যোগাযোগ করুন।"
                    }
                },
                fontFamily = PlusJakartaSansFontFamily,
                fontSize = 13.5.sp,
                color = palette.textSecondary,
                modifier = Modifier.padding(vertical = 10.dp)
            )
        }
    }
}

@Composable
fun ZaraNotificationsScreen(
    palette: ZaraHomePalette,
    appConfig: AppConfig,
    uiLanguage: String = "bn",
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val lang = uiLanguage.lowercase()
    var cleared by remember { mutableStateOf(false) }
    val bgBrush = Brush.verticalGradient(listOf(palette.bgTop, palette.bgMid, palette.bgBottom))

    val notifications = remember(appConfig.announcementHindi, cleared, lang) {
        if (cleared) emptyList()
        else buildList {
            if (appConfig.announcementHindi.isNotBlank()) {
                val noticeTitle = when (lang) {
                    "en" -> "Admin Notice"
                    "hi" -> "एडमिन सूचना"
                    else -> "অ্যাডমিন বার্তা"
                }
                val noticeTime = when (lang) {
                    "en" -> "Just now"
                    "hi" -> "अभी"
                    else -> "এইমাত্র"
                }
                add(Triple(noticeTitle, appConfig.announcementHindi, noticeTime))
            }
            add(
                when (lang) {
                    "en" -> Triple(
                        "Brsti 5.3.0: Cute Female Voices, RGB & Games!",
                        "Enjoy 100% real cute female voices per device, RGB Edge Lighting, Galaxy Phone Launcher, and personal Gemini API Key support.",
                        "New update"
                    )
                    "hi" -> Triple(
                        "Brsti 5.3.0: मधुर लड़की की आवाज़ें, RGB और गेम्स!",
                        "हर फ़ोन पर अलग प्यारी लड़की की आवाज़, RGB एज लाइटिंग, गैलेक्सी लॉन्चर और पर्सनल Gemini API Key सपोर्ट उपलब्ध है।",
                        "नया अपडेट"
                    )
                    else -> Triple(
                        "Brsti 5.3.0: কিউট মেয়ে ভয়েস, RGB ও গেম জোন!",
                        "এখন প্রতিটি ফোনের জন্য আলাদা কিউট মেয়ে ভয়েস, RGB এজ লাইটিং, গ্যালাক্সি লঞ্চার ও নিজস্ব Gemini API Key সাপোর্ট চালু হয়েছে।",
                        "নতুন আপডেট"
                    )
                }
            )
        }
    }

    val headerTitle = when (lang) {
        "en" -> "Notifications"
        "hi" -> "नोटिफ़िकेशन"
        else -> "নোটিফিকেশন"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp)
    ) {
        SecondaryTopHeader(palette = palette, title = headerTitle, onBack = onBack)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = when (lang) {
                    "en" -> "${notifications.size} notifications"
                    "hi" -> "${notifications.size} नोटिफ़िकेशन"
                    else -> "${notifications.size}টি নোটিফিকেশন"
                },
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.5.sp,
                color = palette.textSecondary
            )
            if (notifications.isNotEmpty()) {
                TextButton(onClick = { cleared = true }) {
                    Text(
                        text = when (lang) {
                            "en" -> "Clear all"
                            "hi" -> "सब हटाएं"
                            else -> "সব মুছুন"
                        },
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (notifications.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 60.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when (lang) {
                            "en" -> "No new notifications."
                            "hi" -> "कोई नया नोटिफ़िकेशन नहीं है।"
                            else -> "কোনো নতুন নোটিফিকেশন নেই।"
                        },
                        fontFamily = PlusJakartaSansFontFamily,
                        color = palette.textSecondary
                    )
                }
            } else {
                notifications.forEach { (title, body, time) ->
                    NeumorphicCard(
                        palette = palette,
                        cornerRadius = 24.dp,
                        contentPadding = PaddingValues(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(palette.surfaceSoftTint),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = palette.primaryAccent, modifier = Modifier.size(20.dp))
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = title,
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = body,
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 13.5.sp,
                                    lineHeight = 20.sp,
                                    color = palette.textSecondary
                                )
                                Text(
                                    text = time,
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 11.5.sp,
                                    color = palette.textMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ZaraAccessibilityGuideScreen(
    palette: ZaraHomePalette,
    uiLanguage: String = "bn",
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val lang = uiLanguage.lowercase()
    val bgBrush = Brush.verticalGradient(listOf(palette.bgTop, palette.bgMid, palette.bgBottom))
    val isAccessibilityLive by ZaraPhoneControlAccessibilityService.isConnectedFlow.collectAsStateWithLifecycle()

    fun openSystemAction(action: String) {
        try {
            val intent = Intent(action).apply {
                if (action == Settings.ACTION_APPLICATION_DETAILS_SETTINGS) {
                    data = Uri.fromParts("package", context.packageName, null)
                }
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            val err = when (lang) {
                "en" -> "Please open Phone Settings manually."
                "hi" -> "फ़ोन सेटिंग्स में मैन्युअली खोलें।"
                else -> "ফোনের সেটিংস থেকে ম্যানুয়ালি খুলুন।"
            }
            Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
        }
    }

    val headerTitle = when (lang) {
        "en" -> "Full Phone Control"
        "hi" -> "फुल फ़ोन कंट्रोल"
        else -> "ফুল ফোন কন্ট্রোল"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp)
    ) {
        SecondaryTopHeader(palette = palette, title = headerTitle, onBack = onBack)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Live Full Mobile Control Status Card
            NeumorphicCard(
                palette = palette,
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isAccessibilityLive) {
                                    when (lang) {
                                        "en" -> "✅ Full Mobile Control ACTIVE"
                                        "hi" -> "✅ फुल मोबाइल कंट्रोल चालू है"
                                        else -> "✅ ফুল মোবাইল কন্ট্রোল চালু আছে"
                                    }
                                } else {
                                    when (lang) {
                                        "en" -> "⚡ Enable Full Mobile Control"
                                        "hi" -> "⚡ फुल मोबाइल कंट्रोल चालू करें"
                                        else -> "⚡ ফুল মোবাইল কন্ট্রোল চালু করুন"
                                    }
                                },
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.5.sp,
                                color = if (isAccessibilityLive) Color(0xFF16A34A) else palette.primaryAccent
                            )
                            Text(
                                text = if (isAccessibilityLive) {
                                    when (lang) {
                                        "en" -> "Brsti can now scroll up/down, lock your phone, go Back, and jump Home across apps!"
                                        "hi" -> "बृष्टि अब किसी भी ऐप में स्क्रॉल, फ़ोन लॉक, बैक और होम कंट्रोल कर सकती है!"
                                        else -> "বৃষ্টি এখন যেকোনো অ্যাপে স্ক্রল আপ/ডাউন, ফোন লক, ব্যাক ও হোম কন্ট্রোল করতে পারবে!"
                                    }
                                } else {
                                    when (lang) {
                                        "en" -> "Turn ON 'Brsti Ai' in Accessibility Settings so Brsti can scroll and lock your phone."
                                        "hi" -> "एक्सेसिबिलिटी सेटिंग्स में 'Brsti Ai' चालू करें ताकि बृष्टि फ़ोन कंट्रोल कर सके।"
                                        else -> "Accessibility সেটিংসে 'Brsti Ai' অন করুন যাতে বৃষ্টি আপনার ফোন সম্পূর্ণ নিয়ন্ত্রণ করতে পারে।"
                                    }
                                },
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                color = palette.textSecondary
                            )
                        }
                    }

                    Button(
                        onClick = { ZaraPhoneControlAccessibilityService.openAccessibilitySettings(context) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("open_accessibility_settings_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isAccessibilityLive) Color(0xFF16A34A) else palette.primaryAccent
                        )
                    ) {
                        Text(
                            text = if (isAccessibilityLive) {
                                when (lang) {
                                    "en" -> "Open Accessibility Settings"
                                    "hi" -> "एक्सेसिबिलिटी सेटिंग्स खोलें"
                                    else -> "Accessibility সেটিংস খুলুন"
                                }
                            } else {
                                when (lang) {
                                    "en" -> "Enable Brsti Full Control Now"
                                    "hi" -> "अभी बृष्टि कंट्रोल चालू करें"
                                    else -> "এখনই বৃষ্টি কন্ট্রোল চালু করুন"
                                }
                            },
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White
                        )
                    }

                    // Quick Live Command Examples
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.surfaceSoftTint,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = when (lang) {
                                    "en" -> "24×7 Voice Commands (say 'Brsti ...'):"
                                    "hi" -> "24×7 वॉइस कमांड्स ('Brsti' बोलकर कहें):"
                                    else -> "২৪×৭ ভয়েস কমান্ড ('Brsti' বলে বলুন):"
                                },
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                color = palette.textPrimary
                            )
                            Text(
                                text = when (lang) {
                                    "en" -> "• \"Brsti flashlight on / off\"\n" +
                                        "• \"Brsti open YouTube / WhatsApp\"\n" +
                                        "• \"Brsti scroll down / scroll up\"\n" +
                                        "• \"Brsti lock phone\"\n" +
                                        "• \"Brsti volume up / back / home / screenshot\""
                                    "hi" -> "• \"बृष्टि फ्लैशलाइट ऑन / ऑफ़ करो\"\n" +
                                        "• \"बृष्टि YouTube / WhatsApp खोलो\"\n" +
                                        "• \"बृष्टि स्क्रॉल डाउन / स्क्रॉल अप\"\n" +
                                        "• \"बृष्टि फ़ोन लॉक करो\"\n" +
                                        "• \"बृष्टि वॉल्यूम बढ़ाओ / बैक / होम / स्क्रीनशॉट\""
                                    else -> "• \"বৃষ্টি ফ্ল্যাশলাইট অন / অফ করো\"\n" +
                                        "• \"বৃষ্টি YouTube / WhatsApp খোলো\"\n" +
                                        "• \"বৃষ্টি স্ক্রল ডাউন / স্ক্রল আপ\"\n" +
                                        "• \"বৃষ্টি ফোন লক করো\"\n" +
                                        "• \"বৃষ্টি ভলিউম বাড়াও / ব্যাক / হোম / স্ক্রিনশট\""
                                },
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                color = palette.textSecondary
                            )
                        }
                    }

                    // Quick Hardware Test Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val next = ZaraDeviceCommandHelper.toggleFlashlight(context)
                                Toast.makeText(context, if (next) "Flashlight ON" else "Flashlight OFF", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = when (lang) {
                                    "en" -> "Test Torch"
                                    "hi" -> "टॉर्च टेस्ट"
                                    else -> "টর্চ টেস্ট"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                if (!ZaraPhoneControlAccessibilityService.lockPhoneScreen()) {
                                    ZaraPhoneControlAccessibilityService.openAccessibilitySettings(context)
                                    val msg = when (lang) {
                                        "en" -> "Enable Brsti Ai in Accessibility first"
                                        "hi" -> "पहले एक्सेसिबिलिटी में Brsti Ai चालू करें"
                                        else -> "আগে Accessibility-তে Brsti Ai চালু করুন"
                                    }
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text(
                                text = when (lang) {
                                    "en" -> "Test Lock"
                                    "hi" -> "लॉक टेस्ट"
                                    else -> "লক টেস্ট"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            NeumorphicCard(
                palette = palette,
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = when (lang) {
                            "en" -> "To keep Brsti running smoothly 24×7 in the background:"
                            "hi" -> "बृष्टि को 24×7 बैकग्राउंड में बिना रुके चलाने के लिए:"
                            else -> "২৪×৭ ব্যাকগ্রাউন্ডে বৃষ্টি নিরবচ্ছিন্ন চালাতে:"
                        },
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 13.5.sp,
                        lineHeight = 20.sp,
                        color = palette.textSecondary
                    )

                    AboutMenuCard(
                        palette = palette,
                        icon = Icons.Rounded.BatteryChargingFull,
                        title = when (lang) {
                            "en" -> "Battery: Do not optimize Brsti"
                            "hi" -> "बैटरी: बृष्टि को ऑप्टिमाइज़ न करें"
                            else -> "ব্যাটারি: বৃষ্টিকে অপ্টিমাইজ বন্ধ রাখুন"
                        },
                        subtitle = when (lang) {
                            "en" -> "Prevents Android from pausing 24×7 voice service"
                            "hi" -> "ताकि फ़ोन 24×7 बैकग्राउंड में बंद न करे"
                            else -> "যাতে ফোন ব্যাকগ্রাউন্ডে ২৪×৭ সার্ভিস বন্ধ না করে"
                        },
                        onClick = { openSystemAction(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS) }
                    )
                    AboutMenuCard(
                        palette = palette,
                        icon = Icons.Rounded.Settings,
                        title = when (lang) {
                            "en" -> "Autostart & App Permissions"
                            "hi" -> "ऑटोस्टार्ट और ऐप अनुमतियाँ"
                            else -> "অটোস্টার্ট ও অ্যাপ পারমিশন"
                        },
                        subtitle = when (lang) {
                            "en" -> "Recommended for Xiaomi, Oppo, realme, vivo, Infinix"
                            "hi" -> "Xiaomi, Oppo, realme, vivo, Infinix फ़ोन के लिए"
                            else -> "Xiaomi, Oppo, realme, vivo, Infinix ফোনের জন্য"
                        },
                        onClick = { openSystemAction(Settings.ACTION_APPLICATION_DETAILS_SETTINGS) }
                    )
                    AboutMenuCard(
                        palette = palette,
                        icon = Icons.Outlined.Lightbulb,
                        title = when (lang) {
                            "en" -> "Accessibility switch greyed out?"
                            "hi" -> "एक्सेसिबिलिटी स्विच ग्रे दिख रहा है?"
                            else -> "Accessibility সুইচ ধূসর দেখাচ্ছে?"
                        },
                        subtitle = when (lang) {
                            "en" -> "App info → ⋮ (top right) → Allow restricted settings"
                            "hi" -> "App info → ⋮ (ऊपर दाएं) → Allow restricted settings"
                            else -> "App info → ⋮ (উপরে ডানে) → Allow restricted settings"
                        },
                        onClick = { openSystemAction(Settings.ACTION_APPLICATION_DETAILS_SETTINGS) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun SecondaryTopHeader(
    palette: ZaraHomePalette,
    title: String,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        NeumorphicCircleButton(
            palette = palette,
            onClick = onBack,
            testTag = "secondary_back_button"
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                tint = palette.textPrimary
            )
        }

        Text(
            text = title,
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            color = palette.textPrimary
        )

        NeumorphicCircleButton(
            palette = palette,
            onClick = {},
            testTag = "secondary_bell_button"
        ) {
            Icon(
                imageVector = Icons.Outlined.NotificationsNone,
                contentDescription = null,
                tint = palette.textPrimary
            )
        }
    }
}

@Composable
fun StaggeredItem(
    visible: Boolean,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(260, easing = FastOutSlowInEasing)) +
            slideInVertically(
                initialOffsetY = { it / 3 },
                animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
            )
    ) {
        content()
    }
}
