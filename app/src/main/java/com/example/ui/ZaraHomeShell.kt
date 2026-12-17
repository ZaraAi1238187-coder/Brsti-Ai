package com.example.ui

import android.Manifest
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppConfig
import com.example.data.ChatMessage
import com.example.data.UiState
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.viewmodel.AccessStatus
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class ZaraHomeTab(val title: String) {
    HOME("Brsti"),
    SCANNER("Scanner"),
    YAADEIN("Yaadein"),
    CHAT("Chat")
}

@Composable
fun ZaraHomeShell(
    palette: ZaraHomePalette,
    customCharacterPath: String?,
    accessStatus: AccessStatus,
    appConfig: AppConfig,
    messagesState: UiState<List<ChatMessage>>,
    streamingReply: String?,
    isGenerating: Boolean,
    aiError: String?,
    isSpeaking: Boolean,
    isListening: Boolean,
    memories: List<String>,
    autoRemember: Boolean,
    girlfriendMode: Boolean,
    autonomousCharacter: Boolean,
    voiceFeatureActive: Boolean,
    alwaysActive24x7: Boolean,
    languageCode: String,
    uiLanguage: String = "bn",
    onSelectPalette: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    onMicToggle: () -> Unit,
    onMicPermissionGranted: () -> Unit,
    onToggleVoiceFeatureActive: (Boolean) -> Unit,
    onToggleAlwaysActive24x7: (Boolean) -> Unit,
    onSpeakText: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onClearAiError: () -> Unit,
    onAddMemory: (String) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onToggleAutoRemember: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLicense: () -> Unit,
    onOpenAppOrbit: () -> Unit,
    onLaunchPhoneLauncher: () -> Unit = {},
    onOpenLiveVideoCall: () -> Unit = {},
    onOpenPhotoStudio: () -> Unit = {},
    onOpenVideoStudio: () -> Unit = {},
    onOpenEducationHub: () -> Unit = {},
    onOpenGameZone: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onOpenFeatureLocked: (String) -> Unit,
    onLimitBlockedAttempt: () -> Unit,
    onSecretAdminTriggered: () -> Unit,
    onScanImagePicked: (Uri) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var selectedTab by remember { mutableStateOf(ZaraHomeTab.HOME) }
    var promptText by remember { mutableStateOf("") }
    var showAnnouncementPopup by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onMicPermissionGranted()
            onMicToggle()
        } else {
            val msg = when (uiLanguage.lowercase()) {
                "en" -> "Microphone permission is needed so Brsti can hear you."
                "hi" -> "माइक अनुमति चाहिए ताकि बृष्टि आपको सुन सके।"
                else -> "বৃষ্টি যাতে শুনতে পারে তার জন্য মাইক্রোফোন অনুমতি দিন।"
            }
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    val bgMicPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onMicPermissionGranted()
            onToggleAlwaysActive24x7(true)
        } else {
            val msg = when (uiLanguage.lowercase()) {
                "en" -> "Allow Microphone permission for 24×7 background assistant."
                "hi" -> "24×7 बैकग्राउंड के लिए माइक्रोफ़ोन अनुमति दें।"
                else -> "২৪×৭ ব্যাকগ্রাউন্ডের জন্য মাইক্রোফোন অনুমতি দিন।"
            }
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    fun triggerVoiceMic() {
        if (accessStatus.isTrialExpired) {
            onLimitBlockedAttempt()
            return
        }
        if (!voiceFeatureActive) {
            onToggleVoiceFeatureActive(true)
        }
        if (isListening) {
            onMicToggle()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun sendPromptAndSwitchIfNeeded(text: String, switchToChat: Boolean = false) {
        if (accessStatus.isTrialExpired) {
            onLimitBlockedAttempt()
            return
        }
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return
        onSendMessage(cleaned)
        promptText = ""
        if (switchToChat) {
            selectedTab = ZaraHomeTab.CHAT
        }
    }

    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    val latestZaraMessage = remember(messages, streamingReply) {
        streamingReply?.takeIf { it.isNotBlank() }
            ?: messages.lastOrNull { it.sender == "zara" }?.content
    }

    val shellUi = remember(uiLanguage) { zaraUiStrings(uiLanguage) }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = selectedTab != ZaraHomeTab.SCANNER,
        drawerContent = {
            ZaraNavigationDrawerSheet(
                palette = palette,
                customCharacterPath = customCharacterPath,
                isPremiumOrAdmin = accessStatus.isAdmin || accessStatus.isPremium,
                uiLanguage = uiLanguage,
                onCloseDrawer = { scope.launch { drawerState.close() } },
                onSelectTab = { tab ->
                    selectedTab = tab
                    scope.launch { drawerState.close() }
                },
                onQuickPrompt = { prompt ->
                    scope.launch { drawerState.close() }
                    sendPromptAndSwitchIfNeeded(prompt, switchToChat = true)
                },
                onOpenAppOrbit = {
                    scope.launch { drawerState.close() }
                    onOpenAppOrbit()
                },
                onLaunchPhoneLauncher = {
                    scope.launch { drawerState.close() }
                    onLaunchPhoneLauncher()
                },
                onOpenLiveVideoCall = {
                    scope.launch { drawerState.close() }
                    onOpenLiveVideoCall()
                },
                onOpenPhotoStudio = {
                    scope.launch { drawerState.close() }
                    onOpenPhotoStudio()
                },
                onOpenVideoStudio = {
                    scope.launch { drawerState.close() }
                    onOpenVideoStudio()
                },
                onOpenEducationHub = {
                    scope.launch { drawerState.close() }
                    onOpenEducationHub()
                },
                onOpenGameZone = {
                    scope.launch { drawerState.close() }
                    onOpenGameZone()
                },
                onOpenAbout = {
                    scope.launch { drawerState.close() }
                    onOpenAbout()
                },
                onOpenPrivacy = {
                    scope.launch { drawerState.close() }
                    onOpenPrivacy()
                },
                onOpenNotifications = {
                    scope.launch { drawerState.close() }
                    onOpenNotifications()
                },
                onOpenAccessibility = {
                    scope.launch { drawerState.close() }
                    onOpenAccessibility()
                },
                onOpenFeatureLocked = { title ->
                    scope.launch { drawerState.close() }
                    onOpenFeatureLocked(title)
                },
                onOpenSettings = {
                    scope.launch { drawerState.close() }
                    onOpenSettings()
                },
                onOpenLicense = {
                    scope.launch { drawerState.close() }
                    onOpenLicense()
                },
                onSelectPalette = onSelectPalette,
                onSecretAdminTriggered = {
                    scope.launch { drawerState.close() }
                    onSecretAdminTriggered()
                }
            )
        }
    ) {
        val bgBrush = Brush.verticalGradient(
            colors = listOf(palette.bgTop, palette.bgMid, palette.bgBottom)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (selectedTab == ZaraHomeTab.SCANNER) Color(0xFF0A0F1A) else Color.Transparent)
                .then(
                    if (selectedTab != ZaraHomeTab.SCANNER) Modifier.background(bgBrush) else Modifier
                )
        ) {
            // Ultra-HD High-Graphics Backdrop Art + Luminous Aurora & Floating Bokeh Pearls
            if (selectedTab != ZaraHomeTab.SCANNER) {
                Image(
                    painter = painterResource(
                        id = if (palette.isDark) {
                            R.drawable.img_zara_cosmic_admin_bg_1797436581700
                        } else {
                            R.drawable.img_zara_crystal_bg_1797436581521
                        }
                    ),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = if (palette.isDark) 0.42f else 0.34f,
                    modifier = Modifier.fillMaxSize()
                )
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    // Top-right warm petal bloom
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                palette.secondaryGlow.copy(alpha = if (palette.isDark) 0.24f else 0.34f),
                                palette.primaryAccent.copy(alpha = if (palette.isDark) 0.10f else 0.10f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.88f, h * 0.12f),
                            radius = w * 0.68f
                        ),
                        radius = w * 0.68f,
                        center = Offset(w * 0.88f, h * 0.12f)
                    )
                    // Mid-left luminous crystal halo
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (palette.isDark) 0.08f else 0.62f),
                                palette.surfaceSoftTint.copy(alpha = if (palette.isDark) 0.14f else 0.30f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.14f, h * 0.38f),
                            radius = w * 0.62f
                        ),
                        radius = w * 0.62f,
                        center = Offset(w * 0.14f, h * 0.38f)
                    )
                    // Lower-right soft aurora glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                palette.primaryAccent.copy(alpha = if (palette.isDark) 0.20f else 0.18f),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.80f, h * 0.78f),
                            radius = w * 0.65f
                        ),
                        radius = w * 0.65f,
                        center = Offset(w * 0.80f, h * 0.78f)
                    )
                    // Delicate specular bokeh pearls for high-graphics luxury depth
                    val pearls = arrayOf(
                        Triple(0.14f, 0.18f, 18.dp.toPx()),
                        Triple(0.84f, 0.28f, 12.dp.toPx()),
                        Triple(0.22f, 0.56f, 10.dp.toPx()),
                        Triple(0.90f, 0.52f, 16.dp.toPx()),
                        Triple(0.08f, 0.74f, 14.dp.toPx())
                    )
                    for ((px, py, pr) in pearls) {
                        val c = Offset(w * px, h * py)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (palette.isDark) 0.16f else 0.58f),
                                    Color.Transparent
                                ),
                                center = c,
                                radius = pr
                            ),
                            radius = pr,
                            center = c
                        )
                    }
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .imePadding()
            ) {
                // Top Bar (hidden on dark ZARA VISION scanner which draws its own HUD)
                if (selectedTab != ZaraHomeTab.SCANNER) {
                    val localizedTabTitle = when (selectedTab) {
                        ZaraHomeTab.HOME -> shellUi.tabTitleHome
                        ZaraHomeTab.SCANNER -> shellUi.tabTitleScanner
                        ZaraHomeTab.YAADEIN -> shellUi.tabTitleMemories
                        ZaraHomeTab.CHAT -> shellUi.tabTitleChat
                    }
                    ZaraNeumorphicTopBar(
                        palette = palette,
                        title = localizedTabTitle,
                        hasNotificationDot = appConfig.announcementHindi.isNotBlank(),
                        onMenuClick = { scope.launch { drawerState.open() } },
                        onBellClick = onOpenNotifications
                    )
                }

                // Optional Announcement / Error Banner
                AnimatedVisibility(visible = showAnnouncementPopup && appConfig.announcementHindi.isNotBlank()) {
                    NeumorphicCard(
                        palette = palette,
                        cornerRadius = 18.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = appConfig.announcementHindi,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 13.sp,
                                color = palette.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { showAnnouncementPopup = false },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = !aiError.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFFFE4E6),
                        border = BorderStroke(1.dp, Color(0xFFFB7185))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = aiError.orEmpty(),
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 12.5.sp,
                                color = Color(0xFF9F1239),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = onClearAiError,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Dismiss error",
                                    tint = Color(0xFF9F1239),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // Active Tab Content
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    when (selectedTab) {
                        ZaraHomeTab.HOME -> {
                            ZaraHomeMainContent(
                                palette = palette,
                                customCharacterPath = customCharacterPath,
                                accessStatus = accessStatus,
                                latestZaraReply = latestZaraMessage,
                                isSpeaking = isSpeaking,
                                isListening = isListening,
                                isGenerating = isGenerating,
                                girlfriendMode = girlfriendMode,
                                autonomousCharacter = autonomousCharacter,
                                voiceFeatureActive = voiceFeatureActive,
                                alwaysActive24x7 = alwaysActive24x7,
                                languageCode = languageCode,
                                uiLanguage = uiLanguage,
                                energyCount = (messages.size / 2 + 1).coerceAtLeast(1),
                                promptText = promptText,
                                onPromptChange = { promptText = it },
                                onSendPrompt = { sendPromptAndSwitchIfNeeded(promptText, switchToChat = false) },
                                onQuickAction = { prompt -> sendPromptAndSwitchIfNeeded(prompt, switchToChat = false) },
                                onToggleVoiceFeatureActive = onToggleVoiceFeatureActive,
                                onToggleAlwaysActive24x7 = { nextEnabled ->
                                    if (nextEnabled) {
                                        bgMicPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    } else {
                                        onToggleAlwaysActive24x7(false)
                                    }
                                },
                                onSpeakReply = { line ->
                                    if (accessStatus.isTrialExpired) {
                                        onLimitBlockedAttempt()
                                    } else {
                                        onSpeakText(line)
                                    }
                                },
                                onStopSpeaking = onStopSpeaking,
                                onOpenAppOrbit = onOpenAppOrbit,
                                onLaunchPhoneLauncher = onLaunchPhoneLauncher,
                                onOpenLiveVideoCall = onOpenLiveVideoCall,
                                onOpenPhotoStudio = onOpenPhotoStudio,
                                onOpenVideoStudio = onOpenVideoStudio,
                                onOpenEducationHub = onOpenEducationHub,
                                appConfig = appConfig,
                                onOpenLicense = onOpenLicense
                            )
                        }

                        ZaraHomeTab.CHAT -> {
                            ZaraChatTabContent(
                                palette = palette,
                                messages = messages,
                                streamingReply = streamingReply,
                                isGenerating = isGenerating,
                                promptText = promptText,
                                uiLanguage = uiLanguage,
                                onPromptChange = { promptText = it },
                                onSendPrompt = { sendPromptAndSwitchIfNeeded(promptText, switchToChat = false) },
                                onSpeakText = { line ->
                                    if (accessStatus.isTrialExpired) onLimitBlockedAttempt() else onSpeakText(line)
                                }
                            )
                        }

                        ZaraHomeTab.YAADEIN -> {
                            ZaraMemoriesTabContent(
                                palette = palette,
                                memories = memories,
                                autoRemember = autoRemember,
                                uiLanguage = uiLanguage,
                                onAddMemory = onAddMemory,
                                onDeleteMemory = onDeleteMemory,
                                onToggleAutoRemember = onToggleAutoRemember,
                                onRunTaskPrompt = { taskPrompt ->
                                    sendPromptAndSwitchIfNeeded(taskPrompt, switchToChat = true)
                                }
                            )
                        }

                        ZaraHomeTab.SCANNER -> {
                            ZaraScannerTabContent(
                                palette = palette,
                                isGenerating = isGenerating,
                                uiLanguage = uiLanguage,
                                onBackToHome = { selectedTab = ZaraHomeTab.HOME },
                                onImageCaptured = { uri ->
                                    if (accessStatus.isTrialExpired) {
                                        onLimitBlockedAttempt()
                                    } else {
                                        onScanImagePicked(uri)
                                        selectedTab = ZaraHomeTab.CHAT
                                    }
                                }
                            )
                        }
                    }
                }

                // 5-Slot Neumorphic Bottom Bar (Home | Scan | Raised Center Mic Orb | Memories | Chat)
                ZaraNeumorphicBottomBar(
                    palette = palette,
                    ui = shellUi,
                    selectedTab = selectedTab,
                    isListening = isListening,
                    isDarkScanner = selectedTab == ZaraHomeTab.SCANNER,
                    onSelectTab = { targetTab ->
                        val isProOrAdmin = accessStatus.isAdmin || accessStatus.isPremium
                        when {
                            targetTab == ZaraHomeTab.SCANNER &&
                                appConfig.isButtonPremiumLocked("scanner_vision", isProOrAdmin) -> {
                                onOpenFeatureLocked("Camera Vision & Scanner")
                            }
                            targetTab == ZaraHomeTab.YAADEIN &&
                                appConfig.isButtonPremiumLocked("yaadein_memory", isProOrAdmin) -> {
                                onOpenFeatureLocked("Memory & Chat History")
                            }
                            else -> selectedTab = targetTab
                        }
                    },
                    onCenterMicClick = { triggerVoiceMic() }
                )
            }
        }
    }
}

@Composable
private fun ZaraNeumorphicTopBar(
    palette: ZaraHomePalette,
    title: String,
    hasNotificationDot: Boolean,
    onMenuClick: () -> Unit,
    onBellClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        NeumorphicCircleButton(
            palette = palette,
            onClick = onMenuClick,
            testTag = "home_menu_drawer_button"
        ) {
            Icon(
                imageVector = Icons.Rounded.Menu,
                contentDescription = "Menu",
                tint = palette.textPrimary,
                modifier = Modifier.size(22.dp)
            )
        }

        Text(
            text = title,
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 21.sp,
            color = palette.textPrimary
        )

        Box {
            NeumorphicCircleButton(
                palette = palette,
                onClick = onBellClick,
                testTag = "home_notifications_button"
            ) {
                Icon(
                    imageVector = Icons.Outlined.NotificationsNone,
                    contentDescription = "Notifications",
                    tint = palette.textPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
            if (hasNotificationDot) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-4).dp, y = 4.dp)
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(palette.primaryAccent)
                )
            }
        }
    }
}

@Composable
private fun ZaraHomeMainContent(
    palette: ZaraHomePalette,
    customCharacterPath: String?,
    accessStatus: AccessStatus,
    latestZaraReply: String?,
    isSpeaking: Boolean,
    isListening: Boolean,
    isGenerating: Boolean,
    girlfriendMode: Boolean,
    autonomousCharacter: Boolean,
    voiceFeatureActive: Boolean,
    alwaysActive24x7: Boolean,
    languageCode: String,
    uiLanguage: String = "bn",
    energyCount: Int,
    promptText: String,
    onPromptChange: (String) -> Unit,
    onSendPrompt: () -> Unit,
    onQuickAction: (String) -> Unit,
    onToggleVoiceFeatureActive: (Boolean) -> Unit,
    onToggleAlwaysActive24x7: (Boolean) -> Unit,
    onSpeakReply: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onOpenAppOrbit: () -> Unit,
    onLaunchPhoneLauncher: () -> Unit = {},
    onOpenLiveVideoCall: () -> Unit = {},
    onOpenPhotoStudio: () -> Unit = {},
    onOpenVideoStudio: () -> Unit = {},
    onOpenEducationHub: () -> Unit = {},
    appConfig: AppConfig = AppConfig(),
    onOpenLicense: () -> Unit
) {
    val ui = remember(uiLanguage) { zaraUiStrings(uiLanguage) }
    val isProOrAdmin = accessStatus.isAdmin || accessStatus.isPremium
    val phoneLauncherLocked = appConfig.isButtonPremiumLocked("phone_launcher", isProOrAdmin)
    val liveVideoLocked = appConfig.isButtonPremiumLocked("live_video_call", isProOrAdmin)
    val photoStudioLocked = appConfig.isButtonPremiumLocked("photo_studio", isProOrAdmin)
    val videoStudioLocked = appConfig.isButtonPremiumLocked("video_studio", isProOrAdmin)
    val educationHubLocked = appConfig.isButtonPremiumLocked("education_hub", isProOrAdmin)
    var moodIndex by remember { mutableIntStateOf(0) }
    val moods = ui.moodLabels
    val isAdminRomantic = accessStatus.isAdmin && girlfriendMode

    val greetingLine = remember(isAdminRomantic, uiLanguage) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        if (isAdminRomantic) {
            when (uiLanguage.lowercase()) {
                "bn" -> when (hour) {
                    in 5..11 -> "শুভ সকাল,\nসোনা 💖"
                    in 12..16 -> "কেমন আছো,\nবেবি? 💖"
                    in 17..21 -> "শুভ সন্ধ্যা,\nবাবু 💖"
                    else -> "এখনো জেগে,\nজান? 💖"
                }
                "en" -> when (hour) {
                    in 5..11 -> "Good morning,\nBaby 💖"
                    in 12..16 -> "Hey Sona,\nhow's your day?"
                    in 17..21 -> "Good evening,\nBabu 💖"
                    else -> "Still awake,\nJaan? 💖"
                }
                else -> when (hour) {
                    in 5..11 -> "सुप्रभात,\nसोना 💖"
                    in 12..16 -> "कैसे हो,\nबेबी? 💖"
                    in 17..21 -> "शुभ संध्या,\nबाबू 💖"
                    else -> "अभी तक जागे हो,\nजान? 💖"
                }
            }
        } else {
            when (uiLanguage.lowercase()) {
                "bn" -> when (hour) {
                    in 5..11 -> "হাই বন্ধু,\nশুভ সকাল"
                    in 12..16 -> "হাই বন্ধু,\nকেমন আছো?"
                    in 17..21 -> "হাই বন্ধু,\nশুভ সন্ধ্যা"
                    else -> "এখনো জেগে আছো,\nবন্ধু?"
                }
                "en" -> when (hour) {
                    in 5..11 -> "Hi friend,\ngood morning"
                    in 12..16 -> "Hi friend,\nhow's your day?"
                    in 17..21 -> "Hi friend,\ngood evening"
                    else -> "Still awake,\nfriend?"
                }
                else -> when (hour) {
                    in 5..11 -> "हाय दोस्त,\nशुभ प्रभात"
                    in 12..16 -> "हाय दोस्त,\nकैसे हो?"
                    in 17..21 -> "हाय दोस्त,\nशुभ संध्या"
                    else -> "अभी तक जागे हो,\nदोस्त?"
                }
            }
        }
    }
    val todayDay = remember { SimpleDateFormat("d", Locale.getDefault()).format(Date()) }
    val todayMonth = remember { SimpleDateFormat("MMM", Locale.getDefault()).format(Date()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Free Mode Banner (STRICTLY hidden for Super Admin and Premium!)
            if (!accessStatus.isAdmin && !accessStatus.isPremium) {
                NeumorphicCard(
                    palette = palette,
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(palette.surfaceSoftTint),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = if (accessStatus.isTrialExpired) Color(0xFFE11D48) else palette.primaryAccent,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = when {
                                        accessStatus.isTrialExpired -> ui.freeLimitEndedTitle
                                        !voiceFeatureActive -> "${ui.freePausedPrefix} ${formatCountdown(accessStatus.remainingSeconds)} ${ui.freeMinutesLeftSuffix}"
                                        else -> "${ui.freeModePrefix} ${formatCountdown(accessStatus.remainingSeconds)} ${ui.freeMinutesLeftSuffix}"
                                    },
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    color = when {
                                        accessStatus.isTrialExpired -> Color(0xFFE11D48)
                                        !voiceFeatureActive -> Color(0xFF6366F1)
                                        else -> palette.textPrimary
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (!voiceFeatureActive && !accessStatus.isTrialExpired) {
                                        ui.freeVoiceOffSub
                                    } else {
                                        ui.freeUpgradeSub
                                    },
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 10.5.sp,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            onClick = onOpenLicense,
                            shape = RoundedCornerShape(14.dp),
                            color = palette.primaryAccent,
                            modifier = Modifier.testTag("home_activate_pro_button")
                        ) {
                            Text(
                                text = ui.activateBtn,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            // EXACT VIDEO HERO COMPOSITION:
            // Transparent animated anime Zara stands big & free directly in the pastel gradient
            // BEHIND "Good evening, dost", "1 Energy", and "Gaane | Padhai | Journal"!
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(410.dp)
            ) {
                // Back Layer: Pure transparent animated Zara character (no box, no card, no frame!)
                ZaraAnimatedCharacterStage(
                    palette = palette,
                    customCharacterPath = customCharacterPath,
                    voiceActive = voiceFeatureActive,
                    isSpeaking = isSpeaking,
                    isListening = isListening,
                    isGenerating = isGenerating,
                    girlfriendMode = girlfriendMode,
                    autonomousEnabled = autonomousCharacter,
                    languageCode = languageCode,
                    onToggleVoiceActive = onToggleVoiceFeatureActive,
                    onSpeakReaction = onSpeakReply,
                    onStopSpeaking = onStopSpeaking,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(386.dp)
                        .align(Alignment.TopCenter)
                )

                // Top-Left Overlay: Greeting line + Honest Live Voice Status Indicator
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 6.dp, start = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = greetingLine,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 23.sp,
                        lineHeight = 29.sp,
                        color = palette.textPrimary
                    )
                    val liveStatusLabel = when {
                        !voiceFeatureActive -> when (uiLanguage.lowercase()) {
                            "bn" -> "মিউট • বিশ্রামে আছে"
                            "en" -> "Muted · Resting"
                            else -> "म्यूट · विश्राम में"
                        }
                        isSpeaking -> when (uiLanguage.lowercase()) {
                            "bn" -> "বলছে..."
                            "en" -> "Speaking..."
                            else -> "Bol rahi hai..."
                        }
                        isGenerating -> when (uiLanguage.lowercase()) {
                            "bn" -> "ভাবছে..."
                            "en" -> "Thinking..."
                            else -> "Soch rahi hai..."
                        }
                        isListening -> when (uiLanguage.lowercase()) {
                            "bn" -> "শুনছে..."
                            "en" -> "Listening..."
                            else -> "Sun rahi hai..."
                        }
                        else -> when (uiLanguage.lowercase()) {
                            "bn" -> "কথা বলতে প্রস্তুত"
                            "en" -> "Ready to talk"
                            else -> "Baat ke liye tayyar"
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        !voiceFeatureActive -> Color(0xFF94A3B8)
                                        isListening -> Color(0xFF10B981)
                                        isSpeaking -> palette.primaryAccent
                                        else -> Color(0xFFF59E0B)
                                    }
                                )
                        )
                        Text(
                            text = liveStatusLabel,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = palette.textSecondary
                        )
                    }
                }

                // Top-Right Overlay: 1 Energy Pill + Compact Voice Sleep Toggle + Apps Orbit chip
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 4.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    NeumorphicCard(
                        palette = palette,
                        cornerRadius = 20.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "$energyCount ${ui.energySuffix}",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.5.sp,
                                color = palette.textPrimary
                            )
                        }
                    }

                    // Compact Voice ON / Sleep Toggle Pill (OFF = Zara Sleeps & Limit Paused!)
                    Surface(
                        onClick = {
                            val nextVoice = !voiceFeatureActive
                            if (!nextVoice) onStopSpeaking()
                            onToggleVoiceFeatureActive(nextVoice)
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = if (voiceFeatureActive) {
                            palette.surfaceElevated.copy(alpha = 0.90f)
                        } else {
                            Color(0xFF334155).copy(alpha = 0.92f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (voiceFeatureActive) Color(0xFF10B981).copy(alpha = 0.65f) else Color(0xFF94A3B8)
                        ),
                        modifier = Modifier.testTag("zara_voice_power_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (voiceFeatureActive) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                                contentDescription = if (voiceFeatureActive) "Voice ON" else "Voice OFF",
                                tint = if (voiceFeatureActive) Color(0xFF10B981) else Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (voiceFeatureActive) ui.muteLabel else ui.unmuteLabel,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                color = if (voiceFeatureActive) palette.textPrimary else Color.White
                            )
                        }
                    }

                    // Inside-App 24×7 Background Mic ON/OFF Pill (Stays running in background until turned OFF here!)
                    Surface(
                        onClick = { onToggleAlwaysActive24x7(!alwaysActive24x7) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (alwaysActive24x7) {
                            Color(0xFF0F766E).copy(alpha = 0.90f)
                        } else {
                            Color(0xFF475569).copy(alpha = 0.88f)
                        },
                        border = BorderStroke(
                            1.dp,
                            if (alwaysActive24x7) Color(0xFF2DD4BF) else Color(0xFF94A3B8)
                        ),
                        modifier = Modifier.testTag("zara_bg_24x7_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (alwaysActive24x7) Icons.Rounded.AutoAwesome else Icons.Rounded.Stop,
                                contentDescription = if (alwaysActive24x7) "Background 24x7 Active" else "Background 24x7 Off",
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (alwaysActive24x7) ui.bgOnPill else ui.bgOffPill,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = Color.White
                            )
                        }
                    }

                    // Compact App Orbit Launcher Pill
                    Surface(
                        onClick = onOpenAppOrbit,
                        shape = RoundedCornerShape(16.dp),
                        color = palette.surfaceElevated.copy(alpha = 0.90f),
                        border = BorderStroke(1.dp, palette.primaryAccent.copy(alpha = 0.4f)),
                        modifier = Modifier.testTag("mood_chip_apps_orbit")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Apps,
                                contentDescription = "Apps Orbit",
                                tint = palette.primaryAccent,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = ui.appsPill,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.5.sp,
                                color = palette.textPrimary
                            )
                        }
                    }

                    // Romantic Admin-Only badge (NEVER shown to regular users!)
                    if (isAdminRomantic) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFFE4E6),
                            border = BorderStroke(1.dp, Color(0xFFFB7185))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Favorite,
                                    contentDescription = null,
                                    tint = Color(0xFFE11D48),
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "Admin Love",
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = Color(0xFFBE123C)
                                )
                            }
                        }
                    }
                }

                // Bottom Overlay: 3 Quick Action Chips (Music | Study | Journal) localized!
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionPill(
                        palette = palette,
                        label = ui.chipMusic,
                        icon = Icons.Outlined.MusicNote,
                        onClick = {
                            val prompt = when (languageCode.lowercase()) {
                                "en" -> "Suggest a lovely sweet song for me right now."
                                "hi" -> "मुझे अभी के लिए एक बहुत प्यारा और मधुर गाना सुनाओ या सुझाओ।"
                                else -> "আমাকে খুব সুন্দর একটা মিষ্টি গান সাজেস্ট করো।"
                            }
                            onQuickAction(prompt)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_chip_gaane")
                    )
                    QuickActionPill(
                        palette = palette,
                        label = ui.chipStudy,
                        icon = Icons.Outlined.Book,
                        onClick = onOpenEducationHub,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_chip_padhai")
                    )
                    QuickActionPill(
                        palette = palette,
                        label = ui.chipJournal,
                        icon = Icons.Outlined.Edit,
                        onClick = {
                            val prompt = when (languageCode.lowercase()) {
                                "en" -> "Give me a short positive journal prompt for today."
                                "hi" -> "आज के दिन के लिए एक सकारात्मक छोटा डायरी विचार दो।"
                                else -> "আজকের দিনের জন্য একটা পজিটিভ ছোট ডায়েরি প্রম্পট দাও।"
                            }
                            onQuickAction(prompt)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_chip_journal")
                    )
                }
            }

            // Prominent Front-Row Action Bar: Real Phone Launcher + Live Video Call (with Screen Share)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = onLaunchPhoneLauncher,
                    shape = RoundedCornerShape(20.dp),
                    color = palette.surfaceElevated.copy(alpha = 0.94f),
                    border = BorderStroke(
                        1.2.dp,
                        if (phoneLauncherLocked) Color(0xFFF59E0B) else palette.primaryAccent.copy(alpha = 0.72f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("home_real_phone_launcher_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (phoneLauncherLocked) Icons.Rounded.Lock else Icons.Rounded.RocketLaunch,
                            contentDescription = "Real Phone Launcher",
                            tint = if (phoneLauncherLocked) Color(0xFFF59E0B) else palette.primaryAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                        Text(
                            text = when (uiLanguage.lowercase()) {
                                "bn" -> "ফোন লঞ্চার"
                                "en" -> "Phone Launcher"
                                else -> "फोन लॉन्चर"
                            },
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    onClick = onOpenLiveVideoCall,
                    shape = RoundedCornerShape(20.dp),
                    color = if (liveVideoLocked) palette.surfaceElevated.copy(alpha = 0.94f) else palette.primaryAccent,
                    border = BorderStroke(
                        1.2.dp,
                        if (liveVideoLocked) Color(0xFFF59E0B) else palette.secondaryGlow
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("home_live_video_call_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (liveVideoLocked) Icons.Rounded.Lock else Icons.Rounded.Videocam,
                            contentDescription = "Live Video Call",
                            tint = if (liveVideoLocked) Color(0xFFF59E0B) else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                        Text(
                            text = when (uiLanguage.lowercase()) {
                                "bn" -> "লাইভ ভিডিও কল"
                                "en" -> "Live Video Call"
                                else -> "लाइव वीडियो कॉल"
                            },
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = if (liveVideoLocked) palette.textPrimary else Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Creative & Education Studios Row: Photo Studio | Video Studio | Education Hub
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onOpenPhotoStudio,
                    shape = RoundedCornerShape(18.dp),
                    color = palette.surfaceElevated.copy(alpha = 0.94f),
                    border = BorderStroke(
                        1.dp,
                        if (photoStudioLocked) Color(0xFFF59E0B) else palette.primaryAccent.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("home_photo_studio_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (photoStudioLocked) Icons.Rounded.Lock else Icons.Rounded.AutoFixHigh,
                            contentDescription = "Photo Studio",
                            tint = if (photoStudioLocked) Color(0xFFF59E0B) else Color(0xFFEC4899),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = when (uiLanguage.lowercase()) {
                                "bn" -> "ফটো স্টুডিও"
                                "en" -> "Photo Studio"
                                else -> "फोटो स्टूडियो"
                            },
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    onClick = onOpenVideoStudio,
                    shape = RoundedCornerShape(18.dp),
                    color = palette.surfaceElevated.copy(alpha = 0.94f),
                    border = BorderStroke(
                        1.dp,
                        if (videoStudioLocked) Color(0xFFF59E0B) else Color(0xFF8B5CF6).copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("home_video_studio_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (videoStudioLocked) Icons.Rounded.Lock else Icons.Rounded.MovieCreation,
                            contentDescription = "Video Studio",
                            tint = if (videoStudioLocked) Color(0xFFF59E0B) else Color(0xFF8B5CF6),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = when (uiLanguage.lowercase()) {
                                "bn" -> "ভিডিও এডিট"
                                "en" -> "Video Studio"
                                else -> "वीडियो एडिटर"
                            },
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    onClick = onOpenEducationHub,
                    shape = RoundedCornerShape(18.dp),
                    color = palette.surfaceElevated.copy(alpha = 0.94f),
                    border = BorderStroke(
                        1.dp,
                        if (educationHubLocked) Color(0xFFF59E0B) else Color(0xFF10B981).copy(alpha = 0.50f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("home_education_hub_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (educationHubLocked) Icons.Rounded.Lock else Icons.Rounded.School,
                            contentDescription = "Education Hub",
                            tint = if (educationHubLocked) Color(0xFFF59E0B) else Color(0xFF10B981),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = when (uiLanguage.lowercase()) {
                                "bn" -> "পড়া ও বই"
                                "en" -> "Education"
                                else -> "पढ़ाई और बुक"
                            },
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Live Floating Reply Bubble right below chips when Zara replies
            AnimatedVisibility(
                visible = !latestZaraReply.isNullOrBlank(),
                enter = fadeIn(tween(240)),
                exit = fadeOut(tween(180))
            ) {
                NeumorphicCard(
                    palette = palette,
                    cornerRadius = 20.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = latestZaraReply.orEmpty(),
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = palette.textPrimary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { latestZaraReply?.let(onSpeakReply) },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Speak reply",
                                tint = palette.primaryAccent,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            // 3 Dashboard Widgets (Mausam | Aaj | Mood) — exact Video 3 cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Mausam Card
                NeumorphicCard(
                    palette = palette,
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(104.dp)
                        .clickable {
                            val prompt = when (languageCode.lowercase()) {
                                "en" -> "What is the weather likely to be today and what should I keep in mind?"
                                "hi" -> "आज का मौसम कैसा रहने की संभावना है और मुझे क्या ध्यान रखना चाहिए?"
                                else -> "আজকের আবহাওয়া কেমন থাকতে পারে আর আমার কী সাবধানতা নেওয়া উচিত?"
                            }
                            onQuickAction(prompt)
                        }
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WbSunny,
                                contentDescription = null,
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = ui.cardWeatherTitle,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.5.sp,
                                color = palette.textSecondary
                            )
                        }
                        Text(
                            text = "28°C",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 21.sp,
                            color = palette.textPrimary
                        )
                        Text(
                            text = ui.cardWeatherSub,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 11.sp,
                            color = palette.textMuted,
                            maxLines = 1
                        )
                    }
                }

                // Today (Date) Card
                NeumorphicCard(
                    palette = palette,
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(104.dp)
                        .clickable {
                            val prompt = when (languageCode.lowercase()) {
                                "en" -> "Create a nice, calm daily plan for me today."
                                "hi" -> "आज के दिन के लिए एक अच्छा डेली प्लान बना दो।"
                                else -> "আজকের দিনের জন্য একটা সুন্দর ডেইলি প্ল্যান বানিয়ে দাও।"
                            }
                            onQuickAction(prompt)
                        }
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = ui.cardTodayTitle,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.5.sp,
                            color = palette.textSecondary
                        )
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = todayDay,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 23.sp,
                                color = palette.primaryAccent
                            )
                            Text(
                                text = todayMonth,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = palette.textPrimary,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }
                        Text(
                            text = ui.cardTodaySub,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 11.sp,
                            color = palette.textMuted,
                            maxLines = 1
                        )
                    }
                }

                // Mood Card with glowing heart
                val currentMood = moods[moodIndex % moods.size]
                NeumorphicCard(
                    palette = palette,
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(104.dp)
                        .clickable { moodIndex = (moodIndex + 1) % moods.size }
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = ui.cardMoodTitle,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.5.sp,
                                color = palette.textSecondary
                            )
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = "Mood heart",
                                tint = palette.primaryAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = currentMood.first,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = palette.textPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = currentMood.second,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 10.5.sp,
                            color = palette.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }

        // Floating localized input pill
        ZaraNeumorphicInputPill(
            palette = palette,
            value = promptText,
            onValueChange = onPromptChange,
            placeholder = ui.askZaraPlaceholder,
            isSending = isGenerating,
            onSend = onSendPrompt,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 10.dp)
        )
    }
}

@Composable
private fun QuickActionPill(
    palette: ZaraHomePalette,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    NeumorphicCard(
        palette = palette,
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.primaryAccent,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.5.sp,
                color = palette.textPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ZaraNeumorphicInputPill(
    palette: ZaraHomePalette,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isSending: Boolean,
    onSend: () -> Unit,
    modifier: Modifier = Modifier
) {
    NeumorphicCard(
        palette = palette,
        cornerRadius = 28.dp,
        contentPadding = PaddingValues(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp)
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 14.sp,
                        color = palette.textMuted
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = { onValueChange(it.take(800)) },
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 14.sp,
                        color = palette.textPrimary
                    ),
                    cursorBrush = SolidColor(palette.primaryAccent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { if (!isSending) onSend() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("zara_prompt_input")
                )
            }

            Surface(
                onClick = { if (!isSending && value.isNotBlank()) onSend() },
                shape = CircleShape,
                color = if (value.isNotBlank()) palette.primaryAccent else palette.surfaceSoftTint,
                modifier = Modifier
                    .size(40.dp)
                    .testTag("zara_send_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send",
                        tint = if (value.isNotBlank()) Color.White else palette.primaryAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ZaraNeumorphicBottomBar(
    palette: ZaraHomePalette,
    ui: ZaraUiStrings,
    selectedTab: ZaraHomeTab,
    isListening: Boolean,
    isDarkScanner: Boolean,
    onSelectTab: (ZaraHomeTab) -> Unit,
    onCenterMicClick: () -> Unit
) {
    val barBg = if (isDarkScanner) Color(0xFF111827) else palette.surfaceElevated
    val barBorder = if (isDarkScanner) Color(0xFF263348) else palette.borderLight
    val activeTint = palette.primaryAccent
    val inactiveTint = if (isDarkScanner) Color(0xFF94A3B8) else palette.textMuted

    val infinite = rememberInfiniteTransition(label = "mic_orb_pulse")
    val micGlow by infinite.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isListening) 1.18f else 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isListening) 550 else 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mic_glow"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Soft Floating Pill Bar
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .shadow(
                    elevation = 14.dp,
                    shape = RoundedCornerShape(30.dp),
                    ambientColor = palette.shadowTint,
                    spotColor = palette.shadowTint
                ),
            shape = RoundedCornerShape(30.dp),
            color = barBg,
            border = BorderStroke(1.2.dp, barBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                BottomNavSlot(
                    label = ui.navHome,
                    selected = selectedTab == ZaraHomeTab.HOME,
                    icon = if (selectedTab == ZaraHomeTab.HOME) Icons.Rounded.Home else Icons.Outlined.Home,
                    activeColor = activeTint,
                    inactiveColor = inactiveTint,
                    onClick = { onSelectTab(ZaraHomeTab.HOME) },
                    testTag = "nav_tab_home"
                )
                BottomNavSlot(
                    label = ui.navScan,
                    selected = selectedTab == ZaraHomeTab.SCANNER,
                    icon = Icons.Outlined.QrCodeScanner,
                    activeColor = activeTint,
                    inactiveColor = inactiveTint,
                    onClick = { onSelectTab(ZaraHomeTab.SCANNER) },
                    testTag = "nav_tab_scan"
                )

                // Spacer reserved for raised center Mic Orb
                Spacer(modifier = Modifier.width(64.dp))

                BottomNavSlot(
                    label = ui.navMemories,
                    selected = selectedTab == ZaraHomeTab.YAADEIN,
                    icon = Icons.Outlined.AutoStories,
                    activeColor = activeTint,
                    inactiveColor = inactiveTint,
                    onClick = { onSelectTab(ZaraHomeTab.YAADEIN) },
                    testTag = "nav_tab_yaadein"
                )
                BottomNavSlot(
                    label = ui.navChat,
                    selected = selectedTab == ZaraHomeTab.CHAT,
                    icon = if (selectedTab == ZaraHomeTab.CHAT) Icons.AutoMirrored.Rounded.Chat else Icons.Outlined.ChatBubbleOutline,
                    activeColor = activeTint,
                    inactiveColor = inactiveTint,
                    onClick = { onSelectTab(ZaraHomeTab.CHAT) },
                    testTag = "nav_tab_chat"
                )
            }
        }

        // Raised Glowing Center Mic Orb (exact Video 3 signature element)
        Box(
            modifier = Modifier
                .offset(y = (-14).dp)
                .size(64.dp),
            contentAlignment = Alignment.Center
        ) {
            // Outer glow ring
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .graphicsLayer {
                        scaleX = micGlow
                        scaleY = micGlow
                    }
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                palette.primaryAccent.copy(alpha = if (isListening) 0.55f else 0.30f),
                                Color.Transparent
                            )
                        )
                    )
            )
            // Main glowing orb button
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .shadow(
                        elevation = 12.dp,
                        shape = CircleShape,
                        spotColor = palette.primaryAccent
                    )
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(palette.secondaryGlow, palette.primaryAccent, palette.primaryAccentDeep)
                        )
                    )
                    .border(2.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                    .clickable(onClick = onCenterMicClick)
                    .testTag("center_voice_mic_orb"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = if (isListening) "Stop listening" else "Speak to Brsti",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
private fun BottomNavSlot(
    label: String,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    activeColor: Color,
    inactiveColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) activeColor else inactiveColor,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 10.5.sp,
            color = if (selected) activeColor else inactiveColor
        )
    }
}

@Composable
fun NeumorphicCard(
    palette: ZaraHomePalette,
    modifier: Modifier = Modifier,
    cornerRadius: androidx.compose.ui.unit.Dp = 22.dp,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val glassBorder = Brush.linearGradient(
        colors = if (palette.isDark) {
            listOf(
                Color.White.copy(alpha = 0.28f),
                palette.primaryAccent.copy(alpha = 0.26f),
                palette.borderLight.copy(alpha = 0.35f)
            )
        } else {
            listOf(
                Color.White,
                palette.secondaryGlow.copy(alpha = 0.35f),
                Color.White.copy(alpha = 0.85f)
            )
        }
    )
    val glassFill = Brush.verticalGradient(
        colors = if (palette.isDark) {
            listOf(
                palette.surfaceElevated.copy(alpha = 0.94f),
                palette.surface.copy(alpha = 0.90f)
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.94f),
                palette.surfaceElevated.copy(alpha = 0.86f)
            )
        }
    )
    Surface(
        modifier = modifier.shadow(
            elevation = if (palette.isDark) 8.dp else 12.dp,
            shape = shape,
            ambientColor = palette.shadowTint,
            spotColor = palette.shadowTint
        ),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.3.dp, glassBorder)
    ) {
        Box(
            modifier = Modifier
                .background(glassFill, shape)
                .padding(contentPadding)
        ) {
            content()
        }
    }
}

@Composable
fun NeumorphicCircleButton(
    palette: ZaraHomePalette,
    onClick: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit
) {
    val glassBorder = Brush.linearGradient(
        colors = if (palette.isDark) {
            listOf(Color.White.copy(alpha = 0.30f), palette.primaryAccent.copy(alpha = 0.28f))
        } else {
            listOf(Color.White, palette.secondaryGlow.copy(alpha = 0.42f))
        }
    )
    Surface(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .shadow(
                elevation = if (palette.isDark) 6.dp else 10.dp,
                shape = CircleShape,
                ambientColor = palette.shadowTint,
                spotColor = palette.shadowTint
            )
            .testTag(testTag),
        shape = CircleShape,
        color = palette.surfaceElevated.copy(alpha = if (palette.isDark) 0.92f else 0.94f),
        border = BorderStroke(1.3.dp, glassBorder)
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}
