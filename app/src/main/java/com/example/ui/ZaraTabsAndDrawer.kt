package com.example.ui

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.automirrored.outlined.Rule
import androidx.compose.material.icons.outlined.Policy
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.FlipCameraAndroid
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChatMessage
import com.example.ui.theme.PlusJakartaSansFontFamily

private data class DrawerMenuItem(
    val section: String,
    val label: String,
    val icon: ImageVector,
    val action: () -> Unit
)

@Composable
fun ZaraNavigationDrawerSheet(
    palette: ZaraHomePalette,
    customCharacterPath: String?,
    isPremiumOrAdmin: Boolean,
    uiLanguage: String = "bn",
    onCloseDrawer: () -> Unit,
    onSelectTab: (ZaraHomeTab) -> Unit,
    onQuickPrompt: (String) -> Unit,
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
    onOpenSettings: () -> Unit,
    onOpenLicense: () -> Unit,
    onSelectPalette: (String) -> Unit,
    onSecretAdminTriggered: () -> Unit
) {
    val ui = remember(uiLanguage) { zaraUiStrings(uiLanguage) }
    var searchQuery by remember { mutableStateOf("") }
    var secretTapCount by remember { mutableIntStateOf(0) }
    var lastTapMs by remember { mutableLongStateOf(0L) }
    var showInfoDialog by remember { mutableStateOf<Pair<String, String>?>(null) }

    fun openProToolOrLock(title: String, prompt: String) {
        if (isPremiumOrAdmin) {
            onQuickPrompt(prompt)
        } else {
            onOpenFeatureLocked(title)
        }
    }

    val allItems = remember(isPremiumOrAdmin, ui, uiLanguage) {
        val lang = uiLanguage.lowercase()
        buildList {
            add(DrawerMenuItem(ui.drawerSectionHome, ui.navHome, Icons.Outlined.Home) { onSelectTab(ZaraHomeTab.HOME) })
            add(DrawerMenuItem(ui.drawerSectionHome, ui.drawerLiveVideo, Icons.Rounded.Videocam, onOpenLiveVideoCall))
            add(DrawerMenuItem(ui.drawerSectionHome, ui.drawerPhoneLauncher, Icons.Rounded.RocketLaunch, onLaunchPhoneLauncher))
            add(DrawerMenuItem(ui.drawerSectionHome, ui.drawerAppOrbit, Icons.Rounded.Apps, onOpenAppOrbit))
            add(DrawerMenuItem(ui.drawerSectionHome, ui.drawerPhotoStudio, Icons.Rounded.AutoFixHigh, onOpenPhotoStudio))
            add(DrawerMenuItem(ui.drawerSectionHome, ui.drawerVideoStudio, Icons.Rounded.MovieCreation, onOpenVideoStudio))
            add(DrawerMenuItem(ui.drawerSectionHome, ui.drawerEducationHub, Icons.Rounded.School, onOpenEducationHub))

            add(DrawerMenuItem(ui.drawerSectionWork, ui.drawerMarkets, Icons.AutoMirrored.Rounded.ShowChart) {
                openProToolOrLock(
                    ui.drawerMarkets,
                    when (lang) {
                        "en" -> "Explain today's stock market & crypto trends simply."
                        "hi" -> "आज के शेयर मार्केट और क्रिप्टो ट्रेंड आसान भाषा में बताओ।"
                        else -> "আজকের শেয়ার মার্কেট ও ক্রিপ্টো ট্রেন্ড সহজ ভাষায় বলো।"
                    }
                )
            })
            add(DrawerMenuItem(ui.drawerSectionWork, ui.drawerMarketing, Icons.Outlined.Campaign) {
                openProToolOrLock(
                    ui.drawerMarketing,
                    when (lang) {
                        "en" -> "Give me smart social media marketing ideas for my business."
                        "hi" -> "मेरे बिज़नेस के लिए शानदार सोशल मीडिया मार्केटिंग आइडिया दो।"
                        else -> "আমার বিজনেসের জন্য দারুণ সোশ্যাল মিডিয়া মার্কেটিং আইডিয়া দাও।"
                    }
                )
            })
            add(DrawerMenuItem(ui.drawerSectionWork, ui.drawerDocuments, Icons.Outlined.Description) {
                openProToolOrLock(
                    ui.drawerDocuments,
                    when (lang) {
                        "en" -> "Help me draft a clean, professional email or letter."
                        "hi" -> "एक प्रोफेशनल ईमेल या एप्लिकेशन लिखने में मेरी मदद करो।"
                        else -> "একটা প্রফেশনাল ইমেইল বা অ্যাপ্লিকেশন লিখে দিতে সাহায্য করো।"
                    }
                )
            })
            add(DrawerMenuItem(ui.drawerSectionWork, ui.drawerMyPhotos, Icons.Outlined.PhotoLibrary) {
                onOpenPhotoStudio()
            })
            add(DrawerMenuItem(ui.drawerSectionWork, ui.drawerCoding, Icons.Outlined.Code) {
                openProToolOrLock(
                    ui.drawerCoding,
                    when (lang) {
                        "en" -> "Explain clean modern HTML and CSS structure for a website."
                        "hi" -> "मॉडर्न वेबसाइट बनाने के लिए HTML और CSS स्ट्रक्चर समझाओ।"
                        else -> "মডার্ন ওয়েবসাইট বানানোর জন্য HTML ও CSS স্ট্রাকচার বুঝিয়ে দাও।"
                    }
                )
            })
            add(DrawerMenuItem(ui.drawerSectionWork, ui.drawerTerminal, Icons.Outlined.Terminal) {
                openProToolOrLock(
                    ui.drawerTerminal,
                    when (lang) {
                        "en" -> "Share 5 useful terminal commands for Android & Linux developers."
                        "hi" -> "एंड्रॉइड और लिनक्स डेवलपर के लिए 5 उपयोगी टर्मिनल कमांड बताओ।"
                        else -> "অ্যান্ড্রয়েড ও লিনাক্স ডেভেলপারের সেরা ৫টি টার্মিনাল কমান্ড বলো।"
                    }
                )
            })
            add(DrawerMenuItem(ui.drawerSectionWork, ui.drawerGames, Icons.Outlined.SportsEsports, onOpenGameZone))
            add(DrawerMenuItem(ui.drawerSectionWork, ui.drawerBrowser, Icons.Outlined.Language) {
                openProToolOrLock(
                    ui.drawerBrowser,
                    when (lang) {
                        "en" -> "Tell me 3 exciting science & tech headlines today."
                        "hi" -> "आज की दुनिया की 3 रोचक टेक और साइंस खबरें बताओ।"
                        else -> "আজকের বিশ্বের ৩টি দারুণ টেক ও সায়েন্স খবর বলো।"
                    }
                )
            })

            add(DrawerMenuItem(ui.drawerSectionSystem, ui.drawerSettings, Icons.Outlined.Settings, onOpenSettings))
            add(DrawerMenuItem(ui.drawerSectionSystem, ui.drawerRules, Icons.AutoMirrored.Outlined.Rule, onOpenAccessibility))

            add(DrawerMenuItem(ui.drawerSectionMore, ui.drawerPrivacy, Icons.Outlined.Policy, onOpenPrivacy))
            add(DrawerMenuItem(ui.drawerSectionMore, ui.drawerAbout, Icons.Outlined.Info, onOpenAbout))
            if (!isPremiumOrAdmin) {
                add(DrawerMenuItem(ui.drawerSectionMore, ui.drawerUpgrade, Icons.Outlined.WorkspacePremium, onOpenLicense))
            }
            add(DrawerMenuItem(ui.drawerSectionMore, ui.drawerNotifications, Icons.Outlined.NotificationsNone, onOpenNotifications))
        }
    }

    val filtered = remember(allItems, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) allItems else allItems.filter { it.label.lowercase().contains(q) }
    }
    val sections = remember(filtered) { filtered.groupBy { it.section } }

    ModalDrawerSheet(
        modifier = Modifier
            .widthIn(max = 316.dp)
            .fillMaxHeight(),
        drawerContainerColor = palette.bgTop,
        drawerContentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .border(2.dp, palette.primaryAccent, CircleShape)
                        ) {
                            ZaraCharacterImage(
                                customCharacterPath = customCharacterPath,
                                fullStage = false,
                                contentDescription = "Brsti Avatar",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Column {
                            Text(
                                text = "Brsti",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "by Brsti Ai",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 12.sp,
                                color = palette.textSecondary
                            )
                        }
                    }

                    IconButton(
                        onClick = onCloseDrawer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close drawer",
                            tint = palette.textSecondary
                        )
                    }
                }

                // Quick Theme Color Swatches Row (Soft Pink default, user can change anytime!)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = ui.drawerThemeColor,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.5.sp,
                        color = palette.textSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ZARA_THEME_PALETTES.forEach { option ->
                            val selected = option.key == palette.key
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(option.swatchColor)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) palette.textPrimary else Color.White,
                                        shape = CircleShape
                                    )
                                    .clickable { onSelectPalette(option.key) }
                                    .testTag("drawer_theme_${option.key}"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = option.displayName,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Live Search Input
                NeumorphicCard(
                    palette = palette,
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = palette.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = ui.drawerSearchHint,
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 13.sp,
                                    color = palette.textMuted
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it.take(40) },
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontSize = 13.sp,
                                    color = palette.textPrimary
                                ),
                                cursorBrush = SolidColor(palette.primaryAccent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("drawer_search_input")
                            )
                        }
                    }
                }

                // Scrollable Sections
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    sections.forEach { (sectionTitle, items) ->
                        Text(
                            text = sectionTitle,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp,
                            letterSpacing = 1.sp,
                            color = palette.textMuted,
                            modifier = Modifier.padding(top = 12.dp, bottom = 4.dp, start = 6.dp)
                        )
                        items.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(onClick = item.action)
                                    .padding(horizontal = 10.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.label,
                                    tint = palette.primaryAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = item.label,
                                    fontFamily = PlusJakartaSansFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 14.sp,
                                    color = palette.textPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Discreet Footer — SECRET 7-TAP ADMIN TRIGGER!
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 4.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        val now = System.currentTimeMillis()
                        if (now - lastTapMs > 3800L) {
                            secretTapCount = 1
                        } else {
                            secretTapCount += 1
                        }
                        lastTapMs = now
                        if (secretTapCount >= 7) {
                            secretTapCount = 0
                            onSecretAdminTriggered()
                        }
                    }
                    .testTag("drawer_version_footer"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "v5.2.74 · Brsti Ai",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 11.5.sp,
                    color = palette.textMuted,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        }
    }

    showInfoDialog?.let { (title, body) ->
        AlertDialog(
            onDismissRequest = { showInfoDialog = null },
            title = { Text(title, fontFamily = PlusJakartaSansFontFamily, fontWeight = FontWeight.Bold) },
            text = { Text(body, fontFamily = PlusJakartaSansFontFamily) },
            confirmButton = {
                TextButton(onClick = { showInfoDialog = null }) {
                    Text(
                        when (uiLanguage.lowercase()) {
                            "en" -> "Okay"
                            "hi" -> "ठीक है"
                            else -> "ঠিক আছে"
                        },
                        color = palette.primaryAccent
                    )
                }
            }
        )
    }
}

@Composable
fun ZaraLicenseScreen(
    palette: ZaraHomePalette,
    isHardLocked: Boolean,
    premiumWebsiteUrl: String,
    websiteConnected: Boolean = true,
    licensePriceText: String = "₹999",
    licenseDiscountText: String = "",
    codeRedeeming: Boolean,
    statusMessage: String?,
    uiLanguage: String = "bn",
    onRedeemCode: (String) -> Unit,
    onBack: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val ui = remember(uiLanguage) { zaraUiStrings(uiLanguage) }
    var codeInput by remember { mutableStateOf("") }

    if (!isHardLocked && onBack != null) {
        BackHandler(onBack = onBack)
    }

    val bgBrush = Brush.verticalGradient(listOf(palette.bgTop, palette.bgMid, palette.bgBottom))

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: ← License 🔔
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (!isHardLocked && onBack != null) {
                    NeumorphicCircleButton(
                        palette = palette,
                        onClick = onBack,
                        testTag = "license_back_button"
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = palette.textPrimary
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }

                Text(
                    text = ui.licenseTopTitle,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = palette.textPrimary
                )

                NeumorphicCircleButton(
                    palette = palette,
                    onClick = {
                        Toast.makeText(context, ui.licenseBuyWebsiteBtn, Toast.LENGTH_SHORT).show()
                    },
                    testTag = "license_info_bell"
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsNone,
                        contentDescription = "Info",
                        tint = palette.textPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Glowing Heart Medallion
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .shadow(16.dp, CircleShape, spotColor = palette.primaryAccent)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(palette.secondaryGlow, palette.primaryAccent, palette.primaryAccentDeep)
                            )
                        )
                        .border(2.5.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(42.dp)
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                Text(
                    text = ui.licenseUnlockHeading,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = licensePriceText.ifBlank { "₹999" },
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 22.sp,
                        color = palette.primaryAccent
                    )
                    if (licenseDiscountText.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFFFE4E6),
                            border = BorderStroke(1.dp, Color(0xFFFB7185))
                        ) {
                            Text(
                                text = licenseDiscountText,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = Color(0xFFBE123C),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isHardLocked) ui.licenseHardLockSub else ui.licenseSoftSub,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(28.dp))

                // 6-digit code input card
                NeumorphicCard(
                    palette = palette,
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = ui.licenseCodeLabel,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = palette.textSecondary
                        )

                        OutlinedTextField(
                            value = codeInput,
                            onValueChange = { raw -> codeInput = raw.filter { it.isDigit() }.take(6) },
                            placeholder = { Text("● ● ● ● ● ●", color = palette.textMuted) },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                letterSpacing = 8.sp,
                                textAlign = TextAlign.Center,
                                color = palette.textPrimary
                            ),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.primaryAccent,
                                unfocusedBorderColor = palette.shadowTint.copy(alpha = 0.6f),
                                focusedContainerColor = palette.surface,
                                unfocusedContainerColor = palette.surface
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("license_code_input")
                        )

                        if (!statusMessage.isNullOrBlank()) {
                            Text(
                                text = statusMessage,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontSize = 13.sp,
                                color = palette.primaryAccentDeep,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Gradient Activate karo button
                        Button(
                            onClick = { onRedeemCode(codeInput) },
                            enabled = codeInput.length == 6 && !codeRedeeming,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("license_activate_button"),
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                disabledContainerColor = palette.surfaceSoftTint
                            ),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        brush = Brush.horizontalGradient(
                                            listOf(palette.primaryAccent, palette.primaryAccentDeep)
                                        ),
                                        shape = RoundedCornerShape(18.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (codeRedeeming) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(22.dp)
                                    )
                                } else {
                                    Text(
                                        text = ui.activateBtn,
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.5.sp,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // White elevated website button (zero Google login!)
                Surface(
                    onClick = {
                        if (websiteConnected) {
                            openExternalWebsite(context, premiumWebsiteUrl)
                        } else {
                            Toast.makeText(
                                context,
                                ui.licenseWebsiteOffline,
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .shadow(10.dp, RoundedCornerShape(18.dp), spotColor = palette.shadowTint)
                        .testTag("license_buy_website_button"),
                    shape = RoundedCornerShape(18.dp),
                    color = palette.surfaceElevated,
                    border = BorderStroke(1.2.dp, palette.borderLight)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Language,
                            contentDescription = null,
                            tint = if (websiteConnected) palette.primaryAccent else palette.textMuted,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (websiteConnected) ui.licenseBuyWebsiteBtn else ui.licenseWebsiteOffline,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.5.sp,
                            color = if (websiteConnected) palette.textPrimary else palette.textMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun ZaraChatTabContent(
    palette: ZaraHomePalette,
    messages: List<ChatMessage>,
    streamingReply: String?,
    isGenerating: Boolean,
    promptText: String,
    uiLanguage: String = "bn",
    onPromptChange: (String) -> Unit,
    onSendPrompt: () -> Unit,
    onSpeakText: (String) -> Unit
) {
    val ui = remember(uiLanguage) { zaraUiStrings(uiLanguage) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, streamingReply) {
        val total = messages.size + if (!streamingReply.isNullOrBlank()) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        if (messages.isEmpty() && streamingReply.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = palette.primaryAccent.copy(alpha = 0.7f),
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = ui.askZaraPlaceholder,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 16.sp,
                        color = palette.textSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    ChatBubbleItem(
                        palette = palette,
                        message = msg,
                        onSpeakText = onSpeakText
                    )
                }
                if (!streamingReply.isNullOrBlank()) {
                    item(key = "streaming_zara_reply") {
                        ChatBubbleItem(
                            palette = palette,
                            message = ChatMessage(id = "streaming", sender = "zara", content = streamingReply),
                            onSpeakText = onSpeakText
                        )
                    }
                }
            }
        }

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
private fun ChatBubbleItem(
    palette: ZaraHomePalette,
    message: ChatMessage,
    onSpeakText: (String) -> Unit
) {
    val isUser = message.sender != "zara"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        if (isUser) {
            Surface(
                shape = RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp),
                color = palette.primaryAccent,
                modifier = Modifier.widthIn(max = 290.dp)
            ) {
                Text(
                    text = message.content,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        } else {
            NeumorphicCard(
                palette = palette,
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier.widthIn(max = 310.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = message.content,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = palette.textPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(
                            onClick = { onSpeakText(message.content) },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = "Replay voice",
                                tint = palette.primaryAccent,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ZaraMemoriesTabContent(
    palette: ZaraHomePalette,
    memories: List<String>,
    autoRemember: Boolean,
    uiLanguage: String = "bn",
    onAddMemory: (String) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onToggleAutoRemember: (Boolean) -> Unit,
    onRunTaskPrompt: (String) -> Unit
) {
    val lang = uiLanguage.lowercase()
    var showAddDialog by remember { mutableStateOf(false) }
    var newMemoryText by remember { mutableStateOf("") }

    val learnedTasks = remember(lang) {
        when (lang) {
            "en" -> listOf(
                "Ask Gemini a smart fact" to "Tell me a clever idea and a fresh interesting fact for today.",
                "Plan my day" to "Build a simple daily timetable and to-do plan for me.",
                "Study helper" to "Share the best tips to study faster and remember easily.",
                "Tell a short story" to "Tell me a sweet, inspiring short story.",
                "Daily motivation" to "Give me an uplifting motivational message for today."
            )
            "hi" -> listOf(
                "जेमिनी से पूछो" to "मुझे आज के लिए एक स्मार्ट आइडिया और ज्ञान की नई बात बताओ।",
                "रोज़ का प्लान बनाओ" to "मेरे आज के दिन का टाइम-टेबल और टू-डू प्लान हिंदी में बनाओ।",
                "पढ़ाई में मदद" to "पढ़ाई को आसान और तेज़ याद करने के बेस्ट तरीके बताओ।",
                "प्यारी कहानी सुनाओ" to "मुझे एक छोटी, प्यारी और प्रेरणादायक हिंदी कहानी सुनाओ।",
                "मोटिवेशन दो" to "मुझे आज के लिए एक दमदार मोटिवेशनल हिंदी संदेश सुनाओ।"
            )
            else -> listOf(
                "বৃষ্টির কাছে নতুন কিছু জানো" to "আমাকে আজকের জন্য একটা দারুণ স্মার্ট আইডিয়া ও নতুন তথ্য বলো।",
                "আজকের ডেইলি প্ল্যান বানাও" to "আমার আজকের দিনের জন্য সুন্দর একটা টাইম-টেবল ও কাজের তালিকা বানিয়ে দাও।",
                "পড়াশোনায় সাহায্য" to "সহজে ও দ্রুত পড়া মনে রাখার সেরা কিছু কৌশল বলো।",
                "মিষ্টি গল্প শোনাও" to "আমাকে ছোট্ট, মিষ্টি আর অনুপ্রেরণাদায়ক একটা বাংলা গল্প শোনাও।",
                "মোটিভেশন দাও" to "আজকের জন্য আমাকে একটা দারুণ মোটিভেশনাল বাংলা বার্তা শোনাও।"
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Section 1: About Me
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = when (lang) {
                    "en" -> "About me"
                    "hi" -> "मेरे बारे में"
                    else -> "আমার সম্পর্কে"
                },
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = palette.textPrimary
            )
            Surface(
                onClick = { showAddDialog = true },
                shape = RoundedCornerShape(14.dp),
                color = palette.primaryAccent,
                modifier = Modifier.testTag("memories_add_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = when (lang) {
                            "en" -> "Add"
                            "hi" -> "जोड़ें"
                            else -> "যোগ করুন"
                        },
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = Color.White
                    )
                }
            }
        }

        if (memories.isEmpty()) {
            NeumorphicCard(palette = palette, cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = when (lang) {
                        "en" -> "No saved memories yet. Tap '+' to tell Brsti something about you!"
                        "hi" -> "अभी कोई पर्सनल याद सेव नहीं है। '+' दबाकर बृष्टि को अपने बारे में कुछ बताएं!"
                        else -> "এখনো কোনো ব্যক্তিগত স্মৃতি সেভ করা হয়নি। '+' চেপে বৃষ্টিকে আপনার সম্পর্কে কিছু বলুন!"
                    },
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 13.5.sp,
                    color = palette.textSecondary
                )
            }
        } else {
            memories.forEach { memory ->
                NeumorphicCard(
                    palette = palette,
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = memory,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 13.5.sp,
                            color = palette.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { onDeleteMemory(memory) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete memory",
                                tint = palette.textMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Section 2: Learned tasks
        Text(
            text = when (lang) {
                "en" -> "Quick actions"
                "hi" -> "सीखे हुए टास्क"
                else -> "শেখা কাজসমূহ"
            },
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
            color = palette.textPrimary,
            modifier = Modifier.padding(top = 4.dp)
        )

        learnedTasks.forEach { (title, prompt) ->
            NeumorphicCard(
                palette = palette,
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.5.sp,
                            color = palette.textPrimary
                        )
                        Text(
                            text = when (lang) {
                                "en" -> "1-tap Brsti shortcut"
                                "hi" -> "1-टैप बृष्टि शॉर्टकट"
                                else -> "১-ট্যাপ বৃষ্টি শর্টকাট"
                            },
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 11.5.sp,
                            color = palette.textMuted
                        )
                    }
                    Surface(
                        onClick = { onRunTaskPrompt(prompt) },
                        shape = RoundedCornerShape(14.dp),
                        color = palette.surfaceSoftTint
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = palette.primaryAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = when (lang) {
                                    "en" -> "Run"
                                    "hi" -> "चलाएं"
                                    else -> "চালান"
                                },
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = palette.primaryAccent
                            )
                        }
                    }
                }
            }
        }

        // Section 3: Auto remember toggle
        NeumorphicCard(
            palette = palette,
            cornerRadius = 20.dp,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (lang) {
                            "en" -> "Remember key details automatically"
                            "hi" -> "बात के बाद अपने आप याद रखें"
                            else -> "কথার পর নিজে থেকেই মনে রাখবে"
                        },
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = palette.textPrimary
                    )
                    Text(
                        text = when (lang) {
                            "en" -> "Important personal details save automatically in Memories"
                            "hi" -> "ज़रूरी बातें अपने आप यादों में सेव हो जाएंगी"
                            else -> "গুরুত্বপূর্ণ কথাগুলো আপনা-আপনি স্মৃতিতে সেভ হবে"
                        },
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 11.5.sp,
                        color = palette.textSecondary
                    )
                }
                Switch(
                    checked = autoRemember,
                    onCheckedChange = onToggleAutoRemember,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = palette.primaryAccent
                    ),
                    modifier = Modifier.testTag("memories_auto_remember_switch")
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = {
                Text(
                    when (lang) {
                        "en" -> "Add New Memory"
                        "hi" -> "नई याद जोड़ें"
                        else -> "নতুন স্মৃতি যোগ করুন"
                    },
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                OutlinedTextField(
                    value = newMemoryText,
                    onValueChange = { newMemoryText = it.take(200) },
                    placeholder = {
                        Text(
                            when (lang) {
                                "en" -> "e.g. My favorite color is soft pink"
                                "hi" -> "जैसे: मेरा पसंदीदा रंग गुलाबी है"
                                else -> "যেমন: আমার প্রিয় রঙ হালকা গোলাপি"
                            }
                        )
                    },
                    singleLine = false,
                    maxLines = 3
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newMemoryText.isNotBlank()) {
                            onAddMemory(newMemoryText.trim())
                            newMemoryText = ""
                            showAddDialog = false
                        }
                    }
                ) {
                    Text(
                        when (lang) {
                            "en" -> "Save"
                            "hi" -> "सेव करें"
                            else -> "সেভ করুন"
                        },
                        color = palette.primaryAccent
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text(
                        when (lang) {
                            "en" -> "Cancel"
                            "hi" -> "रद्द करें"
                            else -> "বাতিল"
                        }
                    )
                }
            }
        )
    }
}

@Composable
fun ZaraScannerTabContent(
    palette: ZaraHomePalette,
    isGenerating: Boolean,
    uiLanguage: String = "bn",
    onBackToHome: () -> Unit,
    onImageCaptured: (Uri) -> Unit
) {
    var isBackCam by remember { mutableStateOf(true) }
    var isRecording by remember { mutableStateOf(false) }

    // Zero-permission Android Photo Picker for visual scanning
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onImageCaptured(uri)
        }
    }

    val infinite = rememberInfiniteTransition(label = "zara_vision_hud")
    val radarAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radar_angle"
    )
    val reticlePulse by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "reticle_pulse"
    )

    val visionAccent = palette.primaryAccent

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF070C16))
    ) {
        // Futuristic Radar & Reticle Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.46f)
            val baseR = size.minDimension * 0.30f * reticlePulse

            // Subtle HUD grid lines
            val step = 36.dp.toPx()
            var x = 0f
            while (x < size.width) {
                drawLine(Color(0xFF1E293B).copy(alpha = 0.25f), Offset(x, 0f), Offset(x, size.height), 1f)
                x += step
            }
            var y = 0f
            while (y < size.height) {
                drawLine(Color(0xFF1E293B).copy(alpha = 0.25f), Offset(0f, y), Offset(size.width, y), 1f)
                y += step
            }

            // Concentric glowing rings
            drawCircle(
                color = visionAccent.copy(alpha = 0.25f),
                radius = baseR * 1.24f,
                center = center,
                style = Stroke(width = 1.4.dp.toPx())
            )
            drawCircle(
                color = visionAccent.copy(alpha = 0.55f),
                radius = baseR,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
            drawCircle(
                color = Color(0xFF38BDF8).copy(alpha = 0.45f),
                radius = baseR * 0.56f,
                center = center,
                style = Stroke(width = 1.2.dp.toPx())
            )

            // Rotating scan arc
            rotate(degrees = radarAngle, pivot = center) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(Color.Transparent, visionAccent, Color(0xFF38BDF8), Color.Transparent),
                        center = center
                    ),
                    startAngle = 0f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(center.x - baseR * 1.12f, center.y - baseR * 1.12f),
                    size = androidx.compose.ui.geometry.Size(baseR * 2.24f, baseR * 2.24f),
                    style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Crosshair ticks
            val tick = 14.dp.toPx()
            drawLine(visionAccent, Offset(center.x - baseR - tick, center.y), Offset(center.x - baseR + tick, center.y), 2.dp.toPx())
            drawLine(visionAccent, Offset(center.x + baseR - tick, center.y), Offset(center.x + baseR + tick, center.y), 2.dp.toPx())
            drawLine(visionAccent, Offset(center.x, center.y - baseR - tick), Offset(center.x, center.y - baseR + tick), 2.dp.toPx())
            drawLine(visionAccent, Offset(center.x, center.y + baseR - tick), Offset(center.x, center.y + baseR + tick), 2.dp.toPx())
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top ZARA VISION HUD Header
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(if (isRecording) Color(0xFFEF4444) else visionAccent)
                        )
                        Text(
                            text = "BRSTI VISION",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            letterSpacing = 2.sp,
                            color = Color.White
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF1E293B),
                            border = BorderStroke(1.dp, visionAccent.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = if (isBackCam) "BACK-CAM" else "FRONT-CAM",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                                color = Color(0xFFE2E8F0),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        IconButton(onClick = onBackToHome, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close scanner", tint = Color.White)
                        }
                    }
                }

                Text(
                    text = if (isGenerating) {
                        when (uiLanguage.lowercase()) {
                            "en" -> "> ANALYZING — Brsti is examining the image..."
                            "hi" -> "> विश्लेषण — बृष्टि तस्वीर देख रही है..."
                            else -> "> বিশ্লেষণ হচ্ছে — বৃষ্টি ছবিটি দেখছে..."
                        }
                    } else {
                        when (uiLanguage.lowercase()) {
                            "en" -> "> STANDBY — tap the camera button to scan"
                            "hi" -> "> तैयार — स्कैन करने के लिए कैमरा बटन दबाएं"
                            else -> "> প্রস্তুত — স্ক্যান করতে ক্যামেরা বাটনে ট্যাপ করুন"
                        }
                    },
                    fontFamily = PlusJakartaSansFontFamily,
                    fontSize = 12.sp,
                    color = Color(0xFF94A3B8)
                )
            }

            // Bottom Telemetry + Controls Row (FLIP | Capture | REC)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "FRM 60 FPS",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 11.sp,
                        color = Color(0xFF64748B)
                    )
                    Text(
                        text = "SIG 99% • VISION READY",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 11.sp,
                        color = visionAccent
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    // FLIP
                    Surface(
                        onClick = { isBackCam = !isBackCam },
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF151E31),
                        border = BorderStroke(1.dp, Color(0xFF334155)),
                        modifier = Modifier.testTag("scanner_flip_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FlipCameraAndroid,
                                contentDescription = "Flip camera",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "FLIP",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = Color.White
                            )
                        }
                    }

                    // Center Capture / Pick Photo for Zara Vision
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(palette.secondaryGlow, visionAccent, palette.primaryAccentDeep))
                            )
                            .border(3.dp, Color.White, CircleShape)
                            .clickable {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("scanner_capture_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = "Scan image with Brsti Vision",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    // REC toggle
                    Surface(
                        onClick = { isRecording = !isRecording },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isRecording) Color(0xFF7F1D1D) else Color(0xFF151E31),
                        border = BorderStroke(1.dp, if (isRecording) Color(0xFFEF4444) else Color(0xFF334155)),
                        modifier = Modifier.testTag("scanner_rec_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FiberManualRecord,
                                contentDescription = "Record session",
                                tint = if (isRecording) Color(0xFFFCA5A5) else Color(0xFFEF4444),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "REC",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}
