package com.example.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.InstalledAppItem
import com.example.data.ZaraDeviceCommandHelper
import com.example.data.ZaraOrbitStateBus
import com.example.service.ZaraDeviceAdminReceiver
import com.example.service.ZaraPhoneControlAccessibilityService
import com.example.ui.theme.PlusJakartaSansFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Real Android Galaxy Orbit Launcher Screen (used BOTH as a real Android HOME Launcher Activity
 * AND inside Zara Ai):
 * - Dark cosmic spiral galaxy with glowing blue/purple/cyan nebula arms & floating star particles
 * - Discovers ALL real installed Android applications (multi-page pagination, 10 apps per ring)
 * - Auto-refreshes whenever apps are installed or uninstalled on the device
 * - Voice & touch controlled: Orbit ON/OFF, Show/Hide Icons (without uninstalling), Next/Prev Page,
 *   Set as Default Launcher, Flashlight, Device Admin Lock Screen, and Launch any real app!
 */
@Composable
fun ZaraAppOrbitScreen(
    palette: ZaraHomePalette,
    customCharacterPath: String?,
    isHomeLauncherMode: Boolean = false,
    uiLanguage: String = "bn",
    onSpeak: (String) -> Unit,
    onOpenZaraAssistant: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val isOrbitRotating by ZaraOrbitStateBus.isOrbitRotating.collectAsStateWithLifecycle()
    val areIconsVisible by ZaraOrbitStateBus.areOrbitIconsVisible.collectAsStateWithLifecycle()
    val currentPage by ZaraOrbitStateBus.currentPage.collectAsStateWithLifecycle()

    var installedApps by remember { mutableStateOf<List<InstalledAppItem>>(emptyList()) }
    var heldApp by remember { mutableStateOf<InstalledAppItem?>(null) }
    var torchOn by remember { mutableStateOf(ZaraDeviceCommandHelper.isTorchOn) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var frozenAngle by remember { mutableFloatStateOf(0f) }

    // Load ALL real installed launchable Android apps (no fake icons!)
    LaunchedEffect(refreshTick) {
        installedApps = withContext(Dispatchers.IO) {
            ZaraDeviceCommandHelper.getInstalledLaunchableApps(context, limit = 120)
        }
    }

    // Automatically refresh installed apps whenever an app is installed or removed
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                refreshTick++
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        try {
            context.registerReceiver(receiver, filter)
        } catch (_: Exception) {
        }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    val appsPerPage = 10
    val totalPages = remember(installedApps.size) {
        ((installedApps.size + appsPerPage - 1) / appsPerPage).coerceAtLeast(1)
    }
    val safePage = currentPage.coerceIn(0, totalPages - 1)
    val visiblePageApps = remember(installedApps, safePage) {
        val start = safePage * appsPerPage
        val end = (start + appsPerPage).coerceAtMost(installedApps.size)
        if (start < installedApps.size) installedApps.subList(start, end) else emptyList()
    }

    // Smooth continuous orbit angle when rotating; holds exact frozen angle when stopped!
    LaunchedEffect(isOrbitRotating) {
        while (isOrbitRotating) {
            frozenAngle = (frozenAngle + 0.011f) % (2.0 * PI).toFloat()
            delay(16L)
        }
    }

    val infiniteBg = rememberInfiniteTransition(label = "galaxy_swirl")
    val galaxySpin by infiniteBg.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(animation = tween(durationMillis = 28000, easing = LinearEasing)),
        label = "galaxy_rad"
    )
    val nebulaPulse by infiniteBg.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(animation = tween(durationMillis = 5200, easing = LinearEasing)),
        label = "nebula_pulse"
    )

    val grabScale by animateFloatAsState(
        targetValue = if (heldApp != null) 1.07f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "grab_scale"
    )

    val starParticles = remember {
        List(56) { idx ->
            val a = (idx * 2.39996f)
            val r = 0.14f + (idx % 19) * 0.045f
            Triple(a, r, (1.4f + (idx % 3) * 1.1f))
        }
    }

    val bgBrush = Brush.verticalGradient(
        listOf(Color(0xFF040510), Color(0xFF0D0B28), Color(0xFF050714))
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = if (isHomeLauncherMode) onOpenZaraAssistant else onBack,
                    shape = CircleShape,
                    color = Color(0xFF1A1540),
                    border = BorderStroke(1.dp, Color(0xFF6D48C7)),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("app_orbit_back_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isHomeLauncherMode) Icons.Rounded.AutoAwesome else Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = if (isHomeLauncherMode) "Open Brsti Ai" else "Back",
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = when (uiLanguage.lowercase()) {
                            "bn" -> "বৃষ্টি গ্যালাক্সি লঞ্চার"
                            "hi" -> "बृष्टि गैलेक्सी लॉन्चर"
                            else -> "Brsti Galaxy Launcher"
                        },
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = Color.White
                    )
                    Text(
                        text = "${installedApps.size} real apps • Page ${safePage + 1}/$totalPages",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 11.5.sp,
                        color = Color(0xFF93C5FD)
                    )
                }
            }

            // Set as Real Default Android Launcher button
            Surface(
                onClick = {
                    try {
                        val homeSettings = Intent(Settings.ACTION_HOME_SETTINGS).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK
                        }
                        context.startActivity(homeSettings)
                    } catch (_: Exception) {
                        Toast.makeText(context, "Open Settings -> Default Apps -> Home App -> Brsti Galaxy Launcher", Toast.LENGTH_LONG).show()
                    }
                },
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF172554),
                border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.7f)),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("orbit_set_default_launcher_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Rounded.Home, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(16.dp))
                    Text(
                        text = if (uiLanguage == "bn") "ডিফল্ট লঞ্চার" else "Set Default",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        color = Color.White
                    )
                }
            }
        }

        // Voice-Synchronized Orbit Control Strip (Orbit ON/OFF | Show/Hide Icons | Refresh)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OrbitToggleChip(
                icon = if (isOrbitRotating) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                label = if (isOrbitRotating) {
                    if (uiLanguage == "bn") "অরবিট চালু" else "Orbit ON"
                } else {
                    if (uiLanguage == "bn") "অরবিট বন্ধ" else "Orbit OFF"
                },
                active = isOrbitRotating,
                activeColor = Color(0xFF38BDF8),
                testTag = "orbit_rotate_toggle_button",
                modifier = Modifier.weight(1f),
                onClick = { ZaraOrbitStateBus.setOrbitRotating(!isOrbitRotating) }
            )
            OrbitToggleChip(
                icon = if (areIconsVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                label = if (areIconsVisible) {
                    if (uiLanguage == "bn") "আইকন চালু" else "Icons ON"
                } else {
                    if (uiLanguage == "bn") "আইকন লুকানো" else "Icons OFF"
                },
                active = areIconsVisible,
                activeColor = Color(0xFFA855F7),
                testTag = "orbit_icons_visibility_button",
                modifier = Modifier.weight(1f),
                onClick = { ZaraOrbitStateBus.setOrbitIconsVisible(!areIconsVisible) }
            )
            Surface(
                onClick = { refreshTick++ },
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF1A1540),
                border = BorderStroke(1.dp, Color(0xFF4F46E5).copy(alpha = 0.6f)),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("orbit_refresh_apps_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh apps", tint = Color(0xFF93C5FD), modifier = Modifier.size(20.dp))
                }
            }
        }

        // Main Animated Dark Spiral Galaxy + Circular Orbiting Real Apps Stage
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val minSide = minOf(maxWidth, maxHeight)
            val orbitRadiusDp = (minSide * 0.37f).coerceIn(112.dp, 166.dp)
            val iconSizeDp = 52.dp

            // Spiral Galaxy Nebula + Glowing Blue/Purple/Cyan Particles Canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val maxR = minOf(size.width, size.height) * 0.46f

                // Outer Deep Purple/Blue Cosmic Halo
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF38BDF8).copy(alpha = 0.24f),
                            Color(0xFF7C3AED).copy(alpha = 0.18f),
                            Color(0xFF1D4ED8).copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(cx, cy),
                        radius = maxR * nebulaPulse
                    ),
                    radius = maxR * nebulaPulse,
                    center = Offset(cx, cy)
                )

                // 3 Animated Spiral Galaxy Arms
                for (arm in 0 until 3) {
                    val armOffset = galaxySpin + (arm * (2.0 * PI / 3.0)).toFloat()
                    val path = Path()
                    var started = false
                    for (step in 1..42) {
                        val t = step / 42f
                        val theta = armOffset + t * 3.8f
                        val r = maxR * 0.12f + maxR * 0.86f * t
                        val px = cx + r * cos(theta)
                        val py = cy + r * sin(theta)
                        if (!started) {
                            path.moveTo(px, py)
                            started = true
                        } else {
                            path.lineTo(px, py)
                        }
                    }
                    drawPath(
                        path = path,
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                Color(0xFF38BDF8).copy(alpha = 0.50f),
                                Color(0xFFA855F7).copy(alpha = 0.36f),
                                Color(0xFF2563EB).copy(alpha = 0.22f),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy)
                        ),
                        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Glowing Orbital Rings
                val orbitR = orbitRadiusDp.toPx()
                drawCircle(
                    color = Color(0xFF38BDF8).copy(alpha = 0.34f),
                    radius = orbitR,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.6.dp.toPx())
                )
                drawCircle(
                    color = Color(0xFFA855F7).copy(alpha = 0.20f),
                    radius = orbitR * 0.68f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.dp.toPx())
                )

                // Sparkling Galaxy Starfield Particles
                starParticles.forEachIndexed { i, (baseAngle, radiusFrac, starRadius) ->
                    val a = baseAngle + galaxySpin * (if (i % 2 == 0) 0.35f else -0.25f)
                    val r = maxR * radiusFrac
                    val sx = cx + r * cos(a)
                    val sy = cy + r * sin(a)
                    val starColor = when (i % 3) {
                        0 -> Color(0xFF67E8F9)
                        1 -> Color(0xFFC084FC)
                        else -> Color(0xFF93C5FD)
                    }
                    drawCircle(
                        color = starColor.copy(alpha = 0.72f),
                        radius = starRadius,
                        center = Offset(sx, sy)
                    )
                }
            }

            // Center Living Zara Character in the Galaxy Core
            Box(
                modifier = Modifier
                    .size(164.dp)
                    .graphicsLayer(scaleX = grabScale, scaleY = grabScale)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0xFF2E1A6B), Color(0xFF0E1438))
                        )
                    )
                    .border(
                        width = 2.dp,
                        brush = Brush.sweepGradient(
                            listOf(Color(0xFF38BDF8), Color(0xFFA855F7), Color(0xFF2563EB), Color(0xFF38BDF8))
                        ),
                        shape = CircleShape
                    )
                    .clickable {
                        onSpeak(
                            if (uiLanguage == "bn") "হাই! যেকোনো অ্যাপে ট্যাপ করো, আমি এখনই খুলে দিচ্ছি!"
                            else "Hi! Tap any orbiting app and I will launch it right away!"
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                ZaraCharacterImage(
                    customCharacterPath = customCharacterPath,
                    fullStage = false,
                    contentDescription = "Brsti Galaxy Core",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Circular Orbiting Real Installed Android Apps
            androidx.compose.animation.AnimatedVisibility(
                visible = areIconsVisible,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut()
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    val count = visiblePageApps.size.coerceAtLeast(1)
                    val orbitPx = with(androidx.compose.ui.platform.LocalDensity.current) { orbitRadiusDp.toPx() }
                    visiblePageApps.forEachIndexed { index, app ->
                        val angle = frozenAngle + (2.0 * PI * index / count).toFloat()
                        val ox = (orbitPx * cos(angle)).roundToInt()
                        val oy = (orbitPx * sin(angle)).roundToInt()
                        val isSelected = heldApp?.packageName == app.packageName

                        val iconBitmap = remember(app.packageName) {
                            runCatching {
                                val bmp = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
                                val canvas = AndroidCanvas(bmp)
                                app.icon.setBounds(0, 0, 96, 96)
                                app.icon.draw(canvas)
                                bmp.asImageBitmap()
                            }.getOrNull()
                        }

                        Column(
                            modifier = Modifier
                                .offset { IntOffset(ox, oy) }
                                .clickable {
                                    heldApp = app
                                    onSpeak(
                                        if (uiLanguage == "bn") "${app.label} খুলে দিচ্ছি!"
                                        else "Opening ${app.label}!"
                                    )
                                    scope.launch {
                                        delay(260L)
                                        if (!ZaraDeviceCommandHelper.launchAppByPackage(context, app.packageName)) {
                                            Toast.makeText(context, "Could not launch ${app.label}", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                                .testTag("orbit_app_${app.packageName}"),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(iconSizeDp)
                                    .shadow(if (isSelected) 12.dp else 6.dp, CircleShape)
                                    .clip(CircleShape)
                                    .background(Color(0xFF0F172A).copy(alpha = 0.92f))
                                    .border(
                                        width = if (isSelected) 2.2.dp else 1.2.dp,
                                        color = if (isSelected) Color(0xFF38BDF8) else Color(0xFFA855F7).copy(alpha = 0.72f),
                                        shape = CircleShape
                                    )
                                    .padding(8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (iconBitmap != null) {
                                    Image(
                                        bitmap = iconBitmap,
                                        contentDescription = app.label,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            Text(
                                text = app.label,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .width(64.dp)
                            )
                        }
                    }
                }
            }
        }

        // Multi-Page Pagination Bar (Prev Page | Page Dots | Next Page)
        if (totalPages > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { ZaraOrbitStateBus.previousPage(totalPages) },
                    shape = CircleShape,
                    color = Color(0xFF1A1540),
                    border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.5f)),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("orbit_prev_page_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous page", tint = Color.White)
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Text(
                    text = "Page ${safePage + 1} / $totalPages",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = Color(0xFF93C5FD)
                )
                Spacer(modifier = Modifier.width(14.dp))
                Surface(
                    onClick = { ZaraOrbitStateBus.nextPage(totalPages) },
                    shape = CircleShape,
                    color = Color(0xFF1A1540),
                    border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.5f)),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("orbit_next_page_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next page", tint = Color.White)
                    }
                }
            }
        }

        // Bottom Phone Control Quick Actions (Torch | Lock Screen | Open Zara AI)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    val next = ZaraDeviceCommandHelper.toggleFlashlight(context)
                    torchOn = next
                    onSpeak(if (next) "Flashlight on!" else "Flashlight off!")
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (torchOn) Color(0xFFF59E0B) else Color(0xFF1E1B4B),
                    contentColor = if (torchOn) Color.Black else Color.White
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("orbit_torch_button")
            ) {
                Icon(
                    imageVector = if (torchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = if (torchOn) "Torch ON" else "Torch", fontSize = 12.sp, maxLines = 1)
            }

            Button(
                onClick = {
                    val locked = ZaraDeviceAdminReceiver.tryLockScreenNow(context) ||
                        ZaraPhoneControlAccessibilityService.lockPhoneScreen()
                    if (!locked) {
                        runCatching { context.startActivity(ZaraDeviceAdminReceiver.requestLockAdminIntent(context)) }
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF311B5E),
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("orbit_lock_phone_button")
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = if (uiLanguage == "bn") "ফোন লক" else "Lock", fontSize = 12.sp, maxLines = 1)
            }

            Button(
                onClick = {
                    if (isHomeLauncherMode) onOpenZaraAssistant() else ZaraDeviceCommandHelper.goToDeviceHomeScreen(context)
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF0EA5E9),
                    contentColor = Color.Black
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("orbit_home_button")
            ) {
                Icon(
                    imageVector = if (isHomeLauncherMode) Icons.Rounded.AutoAwesome else Icons.Rounded.Home,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (isHomeLauncherMode) "Brsti Ai" else "Home",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun OrbitToggleChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (active) activeColor.copy(alpha = 0.22f) else Color(0xFF151830),
        border = BorderStroke(1.dp, if (active) activeColor else Color.White.copy(alpha = 0.20f)),
        modifier = modifier
            .height(48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) activeColor else Color.White.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
