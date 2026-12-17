package com.example.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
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

fun openExternalWebsite(context: android.content.Context, rawUrl: String, uiLanguage: String = "bn") {
    val cleanUrl = rawUrl.trim()
    if (cleanUrl.isEmpty() || (!cleanUrl.startsWith("https://") && !cleanUrl.startsWith("http://"))) {
        val msg = when (uiLanguage.lowercase()) {
            "en" -> "Website link has not been set by Admin yet."
            "hi" -> "वेबसाइट लिंक अभी एडमिन द्वारा सेट नहीं किया गया है।"
            else -> "ওয়েবসাইট লিংক এখনো অ্যাডমিন সেট করেননি।"
        }
        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        return
    }
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(cleanUrl))
        context.startActivity(intent)
    } catch (_: Exception) {
        val msg = when (uiLanguage.lowercase()) {
            "en" -> "No browser found to open the website."
            "hi" -> "वेबसाइट खोलने के लिए ब्राउज़र नहीं मिला।"
            else -> "ওয়েবসাইট খোলার জন্য ব্রাউজার পাওয়া যায়নি।"
        }
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun PremiumActivationScreen(
    customCharacterPath: String?,
    isHardLocked: Boolean,
    premiumWebsiteUrl: String,
    codeRedeeming: Boolean,
    statusMessage: String?,
    onRedeemCode: (String) -> Unit,
    onDismiss: (() -> Unit)? = null,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var codeInput by remember { mutableStateOf("") }

    if (!isHardLocked && onDismiss != null) {
        BackHandler(onBack = onDismiss)
    }

    ZaraFullStageBackdrop(
        customCharacterPath = customCharacterPath,
        isSpeaking = false,
        isListening = false,
        isThinking = codeRedeeming,
        dimScrimAlpha = 0.56f
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isHardLocked && onDismiss != null) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("premium_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(id = R.string.back_cd),
                            tint = TextPrimary
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = SolarAmber.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, SolarAmber)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WorkspacePremium,
                            contentDescription = null,
                            tint = SolarAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "BRSTI AI PREMIUM",
                            style = MaterialTheme.typography.labelMedium,
                            color = SolarAmber
                        )
                    }
                }

                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("premium_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = stringResource(id = R.string.sign_out),
                        tint = TextPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            ZaraCharacterAvatar(
                size = 152.dp,
                isSpeaking = false,
                isListening = false,
                isThinking = codeRedeeming,
                customCharacterPath = customCharacterPath
            )

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = if (isHardLocked) {
                    "फ्री समय समाप्त हो गया है"
                } else {
                    stringResource(id = R.string.premium_title)
                },
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(id = R.string.premium_expired_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColors = listOf(SolarAmber.copy(alpha = 0.7f), NeonCyan.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Key,
                            contentDescription = null,
                            tint = SolarAmber
                        )
                        Text(
                            text = stringResource(id = R.string.enter_code_label),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (i in 0 until 6) {
                            val ch = codeInput.getOrNull(i)?.toString() ?: ""
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp),
                                shape = RoundedCornerShape(12.dp),
                                color = ObsidianSurfaceElevated,
                                border = BorderStroke(
                                    width = 1.5.dp,
                                    color = if (ch.isNotEmpty()) NeonCyan else ObsidianBorder
                                )
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = ch.ifEmpty { "•" },
                                        style = MaterialTheme.typography.headlineLarge,
                                        color = if (ch.isNotEmpty()) NeonCyan else TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = { raw ->
                            codeInput = raw.filter { it.isDigit() }.take(6)
                        },
                        label = { Text("6 अंकों का कोड (जैसे 482916)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = ObsidianBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedLabelColor = NeonCyan,
                            unfocusedLabelColor = TextSecondary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("six_digit_code_input")
                    )

                    if (!statusMessage.isNullOrBlank()) {
                        val isSuccess = statusMessage.contains("बधाई")
                        Text(
                            text = statusMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isSuccess) EmeraldPulse else CrimsonAlert
                        )
                    }

                    Button(
                        onClick = { onRedeemCode(codeInput) },
                        enabled = codeInput.length == 6 && !codeRedeeming,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("activate_code_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        if (codeInput.length == 6) {
                                            listOf(NeonCyan, ElectricViolet)
                                        } else {
                                            listOf(ObsidianBorder, ObsidianBorder)
                                        }
                                    ),
                                    shape = RoundedCornerShape(14.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (codeRedeeming) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    text = stringResource(id = R.string.activate_code_btn),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = { openExternalWebsite(context, premiumWebsiteUrl) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("buy_premium_website_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SolarAmber,
                    contentColor = ObsidianDeep
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Language,
                        contentDescription = null,
                        tint = ObsidianDeep
                    )
                    Text(
                        text = stringResource(id = R.string.buy_premium_website_btn),
                        style = MaterialTheme.typography.titleMedium,
                        color = ObsidianDeep
                    )
                }
            }

            if (isHardLocked) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "कोड डालने के तुरंत बाद सभी फीचर्स खुल जाएंगे",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun BannedAccountScreen(
    customCharacterPath: String?,
    uiLanguage: String = "bn",
    onSignOut: () -> Unit
) {
    val bannedTitleText = when (uiLanguage.lowercase()) {
        "en" -> "Device Access Suspended"
        "hi" -> "यह डिवाइस सस्पेंड कर दिया गया है"
        else -> "এই ডিভাইসটি ব্যান করা হয়েছে"
    }
    val bannedDescText = when (uiLanguage.lowercase()) {
        "en" -> "Access to Brsti Ai has been restricted for this device by the Admin."
        "hi" -> "एडमिन द्वारा इस डिवाइस पर Brsti Ai की अनुमति बंद कर दी गई है।"
        else -> "অ্যাডমিনের মাধ্যমে এই ডিভাইসে Brsti Ai ব্যবহারের অনুমতি বন্ধ করা হয়েছে।"
    }
    val signOutLabel = when (uiLanguage.lowercase()) {
        "en" -> "Sign Out"
        "hi" -> "साइन आउट"
        else -> "সাইন আউট"
    }
    ZaraFullStageBackdrop(
        customCharacterPath = customCharacterPath,
        dimScrimAlpha = 0.78f
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp)
                .widthIn(max = 480.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColors = listOf(CrimsonAlert, CrimsonAlert.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Block,
                        contentDescription = null,
                        tint = CrimsonAlert,
                        modifier = Modifier.size(64.dp)
                    )
                    Text(
                        text = bannedTitleText,
                        style = MaterialTheme.typography.headlineMedium,
                        color = CrimsonAlert,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = bannedDescText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("banned_sign_out_button"),
                        border = BorderStroke(1.dp, CrimsonAlert),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = signOutLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                }
            }
        }
    }
}
