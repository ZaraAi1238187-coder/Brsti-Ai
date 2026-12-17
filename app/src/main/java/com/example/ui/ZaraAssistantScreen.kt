package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.AppConfig
import com.example.data.ChatMessage
import com.example.data.DeviceTelemetryHelper
import com.example.data.UiState
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceElevated
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.AccessStatus

private val QUICK_HINDI_PROMPTS = listOf(
    "हाय बृष्टि, अपना परिचय दो",
    "आज के लिए मोटिवेशनल विचार",
    "एक मज़ेदार कहानी सुनाओ",
    "मेरा आज का दिन प्लान करो"
)

fun formatCountdown(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val mins = safe / 60L
    val secs = safe % 60L
    return String.format(java.util.Locale.US, "%02d:%02d", mins, secs)
}

@Composable
fun ZaraAssistantScreen(
    customCharacterPath: String?,
    accessStatus: AccessStatus,
    appConfig: AppConfig,
    messagesState: UiState<List<ChatMessage>>,
    streamingReply: String?,
    isGenerating: Boolean,
    aiError: String?,
    autoSpeakHindi: Boolean,
    isSpeaking: Boolean,
    isListening: Boolean,
    onSendMessage: (String) -> Unit,
    onMicToggle: () -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onSpeakText: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onClearAiError: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPremiumSheet: () -> Unit,
    onRequestLocationSync: () -> Unit
) {
    val context = LocalContext.current
    var inputText by remember { mutableStateOf("") }
    var showFullChatOverlay by remember { mutableStateOf(false) }
    var micPermissionError by remember { mutableStateOf<String?>(null) }
    var hasLocationPermission by remember {
        mutableStateOf(DeviceTelemetryHelper.hasLocationPermission(context))
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micPermissionError = null
            onMicToggle()
        } else {
            micPermissionError = "हिंदी में बोलने के लिए माइक्रोफ़ोन की अनुमति आवश्यक है।"
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasLocationPermission = granted
        if (granted) {
            onRequestLocationSync()
        }
    }

    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    val latestZaraMessage = remember(messages) {
        messages.lastOrNull { it.sender == "zara" }?.content
    }
    val liveSubtitleText = when {
        streamingReply != null -> streamingReply.ifBlank { "बृष्टि सोच रही है…" }
        isListening -> "मैं ध्यान से सुन रही हूँ… हिंदी में बोलिए"
        !latestZaraMessage.isNullOrBlank() -> latestZaraMessage
        else -> "हाय! मैं बृष्टि एआई हूँ। नीचे माइक दबाकर बोलिए या हिंदी में संदेश लिखिए।"
    }

    val listState = rememberLazyListState()
    LaunchedEffect(messages.size, streamingReply, showFullChatOverlay) {
        val totalItems = messages.size + if (streamingReply != null) 1 else 0
        if (showFullChatOverlay && totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    val liveStatusLabel = when {
        isListening -> "सुन रही हूँ…"
        isGenerating -> "सोच रही हूँ…"
        isSpeaking -> "बोल रही हूँ…"
        else -> "ऑनलाइन • लाइव 3D"
    }

    fun triggerMic() {
        val hasAudio = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasAudio) {
            onMicToggle()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    ZaraFullStageBackdrop(
        customCharacterPath = customCharacterPath,
        isSpeaking = isSpeaking,
        isListening = isListening,
        isThinking = isGenerating,
        dimScrimAlpha = if (showFullChatOverlay) 0.58f else 0.14f
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            val maxContentWidth = if (maxWidth >= 720.dp) 680.dp else maxWidth

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = maxContentWidth)
                    .align(Alignment.Center)
            ) {
                // Floating Top Holographic HUD
                ZaraTopHudBar(
                    statusLabel = liveStatusLabel,
                    accessStatus = accessStatus,
                    autoSpeakHindi = autoSpeakHindi,
                    isSpeaking = isSpeaking,
                    showChatOverlay = showFullChatOverlay,
                    onToggleChatOverlay = { showFullChatOverlay = !showFullChatOverlay },
                    onToggleAutoSpeak = {
                        if (isSpeaking) onStopSpeaking()
                        onToggleAutoSpeak(!autoSpeakHindi)
                    },
                    onOpenSettings = onOpenSettings,
                    onOpenPremiumSheet = onOpenPremiumSheet
                )

                // Optional Admin Hindi Announcement
                if (appConfig.announcementHindi.isNotBlank()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = ElectricViolet.copy(alpha = 0.28f),
                        border = BorderStroke(1.dp, ElectricViolet.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = appConfig.announcementHindi,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Transparent Live Location Permission Banner
                if (!hasLocationPermission) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .clickable {
                                locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                            }
                            .testTag("enable_location_banner"),
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianNight.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "लाइव लोकेशन सिंक करने के लिए अनुमति दें",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary
                                )
                            }
                            Text(
                                text = "चालू करें",
                                style = MaterialTheme.typography.labelLarge,
                                color = NeonCyan
                            )
                        }
                    }
                }

                // Middle Area: Either Unobstructed Full-Screen Live Character Stage OR Translucent Chat Overlay
                if (showFullChatOverlay) {
                    ChatOverlayList(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        messagesState = messagesState,
                        messages = messages,
                        streamingReply = streamingReply,
                        isGenerating = isGenerating,
                        isSpeaking = isSpeaking,
                        listState = listState,
                        onSpeakText = onSpeakText,
                        onStopSpeaking = onStopSpeaking
                    )
                } else {
                    // Unobstructed full-screen view of Zara standing in center + Live Subtitle + Floating Voice Orb at bottom
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.Bottom,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Live Floating Hindi Subtitle Glass Card over lower foreground
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = ObsidianNight.copy(alpha = 0.72f),
                            borderColors = listOf(
                                if (isListening) ElectricViolet else NeonCyan.copy(alpha = 0.65f),
                                ElectricViolet.copy(alpha = 0.45f)
                            ),
                            cornerRadius = 20.dp
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "BRSTI AI • हिंदी लाइव",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = NeonCyan
                                    )
                                    if (!latestZaraMessage.isNullOrBlank() && streamingReply == null) {
                                        IconButton(
                                            onClick = {
                                                if (isSpeaking) onStopSpeaking()
                                                else onSpeakText(latestZaraMessage)
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isSpeaking) {
                                                    Icons.Default.Stop
                                                } else {
                                                    Icons.AutoMirrored.Filled.VolumeUp
                                                },
                                                contentDescription = stringResource(id = R.string.voice_toggle_cd),
                                                tint = NeonCyan,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = liveSubtitleText,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = TextPrimary,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Quick Hindi Prompt Pills
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(QUICK_HINDI_PROMPTS) { prompt ->
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onSendMessage(prompt) },
                                    shape = RoundedCornerShape(16.dp),
                                    color = ObsidianNight.copy(alpha = 0.78f),
                                    border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = prompt,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Pulsing Center Holographic Voice Orb
                        VoiceOrbButton(
                            isListening = isListening,
                            isSpeaking = isSpeaking,
                            isGenerating = isGenerating,
                            onClick = ::triggerMic
                        )

                        Spacer(modifier = Modifier.height(4.dp))
                    }
                }

                ErrorBanner(aiError ?: micPermissionError) {
                    onClearAiError()
                    micPermissionError = null
                }

                CommandDock(
                    inputText = inputText,
                    onInputChange = { inputText = it },
                    isGenerating = isGenerating,
                    isListening = isListening,
                    onSend = {
                        val text = inputText.trim()
                        if (text.isNotEmpty()) {
                            inputText = ""
                            onSendMessage(text)
                        }
                    },
                    onMicClick = ::triggerMic
                )
            }
        }
    }
}

@Composable
private fun VoiceOrbButton(
    isListening: Boolean,
    isSpeaking: Boolean,
    isGenerating: Boolean,
    onClick: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "voice_orb")
    val orbScale by infinite.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isListening || isSpeaking) 1.12f else 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isListening || isSpeaking) 600 else 1800,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_scale"
    )

    Box(
        modifier = Modifier
            .size(72.dp)
            .scale(orbScale)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = when {
                        isListening -> listOf(CrimsonAlert, ElectricViolet)
                        isSpeaking -> listOf(NeonCyan, ElectricViolet)
                        else -> listOf(NeonCyan.copy(alpha = 0.9f), ElectricViolet.copy(alpha = 0.85f))
                    }
                )
            )
            .clickable(onClick = onClick)
            .testTag("center_voice_orb_button"),
        contentAlignment = Alignment.Center
    ) {
        if (isGenerating) {
            CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                color = Color.White,
                strokeWidth = 2.6.dp
            )
        } else {
            Icon(
                imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                contentDescription = stringResource(id = R.string.mic_cd),
                tint = Color.White,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
private fun ZaraTopHudBar(
    statusLabel: String,
    accessStatus: AccessStatus,
    autoSpeakHindi: Boolean,
    isSpeaking: Boolean,
    showChatOverlay: Boolean,
    onToggleChatOverlay: () -> Unit,
    onToggleAutoSpeak: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPremiumSheet: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "BRSTI AI",
                style = MaterialTheme.typography.headlineLarge,
                color = TextPrimary
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (isSpeaking) NeonCyan else EmeraldPulse)
                )
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonCyan
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            when {
                accessStatus.isAdmin -> {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = ElectricViolet.copy(alpha = 0.34f),
                        border = BorderStroke(1.dp, ElectricViolet)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "ADMIN",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                        }
                    }
                }

                accessStatus.isPremium -> {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SolarAmber.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, SolarAmber)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WorkspacePremium,
                                contentDescription = null,
                                tint = SolarAmber,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "PRO",
                                style = MaterialTheme.typography.labelMedium,
                                color = SolarAmber
                            )
                        }
                    }
                }

                else -> {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onOpenPremiumSheet)
                            .testTag("trial_timer_chip"),
                        shape = RoundedCornerShape(20.dp),
                        color = if (accessStatus.remainingSeconds <= 120L) {
                            CrimsonAlert.copy(alpha = 0.35f)
                        } else {
                            ObsidianNight.copy(alpha = 0.82f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (accessStatus.remainingSeconds <= 120L) CrimsonAlert else NeonCyan.copy(alpha = 0.6f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Timer,
                                contentDescription = null,
                                tint = if (accessStatus.remainingSeconds <= 120L) CrimsonAlert else SolarAmber,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = formatCountdown(accessStatus.remainingSeconds),
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            IconButton(
                onClick = onToggleChatOverlay,
                modifier = Modifier
                    .size(44.dp)
                    .testTag("toggle_chat_overlay_button")
            ) {
                Icon(
                    imageVector = if (showChatOverlay) Icons.Default.Close else Icons.AutoMirrored.Filled.Chat,
                    contentDescription = "चैट हिस्ट्री देखें",
                    tint = if (showChatOverlay) NeonCyan else TextPrimary
                )
            }

            IconButton(
                onClick = onToggleAutoSpeak,
                modifier = Modifier
                    .size(44.dp)
                    .testTag("voice_toggle_button")
            ) {
                Icon(
                    imageVector = if (autoSpeakHindi) {
                        Icons.AutoMirrored.Filled.VolumeUp
                    } else {
                        Icons.AutoMirrored.Filled.VolumeOff
                    },
                    contentDescription = stringResource(id = R.string.voice_toggle_cd),
                    tint = if (autoSpeakHindi) NeonCyan else TextSecondary
                )
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .size(44.dp)
                    .testTag("open_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = stringResource(id = R.string.settings_cd),
                    tint = TextPrimary
                )
            }
        }
    }
}

@Composable
private fun ChatOverlayList(
    modifier: Modifier,
    messagesState: UiState<List<ChatMessage>>,
    messages: List<ChatMessage>,
    streamingReply: String?,
    isGenerating: Boolean,
    isSpeaking: Boolean,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onSpeakText: (String) -> Unit,
    onStopSpeaking: () -> Unit
) {
    Box(modifier = modifier) {
        when {
            messagesState is UiState.Loading -> {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                    color = NeonCyan
                )
            }

            messages.isEmpty() && streamingReply == null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "अभी कोई चैट हिस्ट्री नहीं है — बृष्टि से बातचीत शुरू करें!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            else -> {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(messages, key = { it.id.ifBlank { it.hashCode().toString() } }) { msg ->
                        ChatBubble(
                            sender = msg.sender,
                            content = msg.content,
                            isSpeaking = isSpeaking,
                            onSpeakClick = { onSpeakText(msg.content) },
                            onStopClick = onStopSpeaking
                        )
                    }

                    if (streamingReply != null) {
                        item(key = "streaming_reply") {
                            ChatBubble(
                                sender = "zara",
                                content = streamingReply.ifBlank { "बृष्टि सोच रही है…" },
                                isStreaming = isGenerating,
                                isSpeaking = false,
                                onSpeakClick = {},
                                onStopClick = {}
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    sender: String,
    content: String,
    isStreaming: Boolean = false,
    isSpeaking: Boolean = false,
    onSpeakClick: () -> Unit,
    onStopClick: () -> Unit
) {
    val isZara = sender == "zara"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isZara) Arrangement.Start else Arrangement.End
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 320.dp),
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isZara) 4.dp else 18.dp,
                bottomEnd = if (isZara) 18.dp else 4.dp
            ),
            color = if (isZara) {
                ObsidianSurface.copy(alpha = 0.88f)
            } else {
                ElectricViolet.copy(alpha = 0.42f)
            },
            border = BorderStroke(
                width = 1.dp,
                color = if (isZara) NeonCyan.copy(alpha = 0.48f) else ElectricViolet.copy(alpha = 0.78f)
            )
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isZara) "BRSTI AI" else "आप",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isZara) NeonCyan else TextSecondary
                    )
                    if (isZara && !isStreaming) {
                        IconButton(
                            onClick = if (isSpeaking) onStopClick else onSpeakClick,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = if (isSpeaking) {
                                    Icons.Default.Stop
                                } else {
                                    Icons.AutoMirrored.Filled.VolumeUp
                                },
                                contentDescription = stringResource(id = R.string.voice_toggle_cd),
                                tint = NeonCyan,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary
                )
            }
        }
    }
}

@Composable
private fun ErrorBanner(
    message: String?,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(visible = !message.isNullOrBlank()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            shape = RoundedCornerShape(12.dp),
            color = CrimsonAlert.copy(alpha = 0.28f),
            border = BorderStroke(1.dp, CrimsonAlert)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = message.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onDismiss) {
                    Text("बंद करें", color = NeonCyan)
                }
            }
        }
    }
}

@Composable
private fun CommandDock(
    inputText: String,
    onInputChange: (String) -> Unit,
    isGenerating: Boolean,
    isListening: Boolean,
    onSend: () -> Unit,
    onMicClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        shape = RoundedCornerShape(24.dp),
        color = ObsidianNight.copy(alpha = 0.9f),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(listOf(NeonCyan.copy(alpha = 0.55f), ElectricViolet.copy(alpha = 0.55f)))
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = onMicClick,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (isListening) CrimsonAlert else ObsidianSurfaceElevated
                    )
                    .testTag("mic_button")
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                    contentDescription = stringResource(id = R.string.mic_cd),
                    tint = if (isListening) Color.White else NeonCyan
                )
            }

            OutlinedTextField(
                value = inputText,
                onValueChange = onInputChange,
                placeholder = {
                    Text(
                        text = stringResource(id = R.string.ask_zara_hint),
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                singleLine = false,
                maxLines = 3,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSend() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    cursorColor = NeonCyan
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_prompt_input")
            )

            IconButton(
                onClick = onSend,
                enabled = !isGenerating && inputText.isNotBlank(),
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            if (inputText.isNotBlank() && !isGenerating) {
                                listOf(NeonCyan, ElectricViolet)
                            } else {
                                listOf(ObsidianBorder, ObsidianBorder)
                            }
                        )
                    )
                    .testTag("send_message_button")
            ) {
                if (isGenerating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = ObsidianDeep,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = stringResource(id = R.string.send_cd),
                        tint = Color.White
                    )
                }
            }
        }
    }
}
