package com.example.ui

import androidx.compose.ui.graphics.Color

/**
 * Dynamic neumorphic pastel theme palettes for Zara Ai's Video-3 Home/Drawer/Tabs.
 * Default is Soft Pink ("pink") as requested; users can switch colors anytime!
 */
data class ZaraHomePalette(
    val key: String,
    val displayName: String,
    val swatchColor: Color,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceSoftTint: Color,
    val borderLight: Color,
    val shadowTint: Color,
    val primaryAccent: Color,
    val primaryAccentDeep: Color,
    val secondaryGlow: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val isDark: Boolean = false
)

val ZARA_THEME_PALETTES: List<ZaraHomePalette> = listOf(
    ZaraHomePalette(
        key = "pink",
        displayName = "Soft Pink",
        swatchColor = Color(0xFFEC4899),
        bgTop = Color(0xFFFFF0F7),
        bgMid = Color(0xFFFDE3F0),
        bgBottom = Color(0xFFFAD4E8),
        surface = Color(0xFFFFF8FB),
        surfaceElevated = Color(0xFFFFFFFF),
        surfaceSoftTint = Color(0xFFFBD8EA),
        borderLight = Color(0xFFFFFFFF),
        shadowTint = Color(0xFFE5A4C5),
        primaryAccent = Color(0xFFEC4899),
        primaryAccentDeep = Color(0xFFDB2777),
        secondaryGlow = Color(0xFFFF8EC7),
        textPrimary = Color(0xFF281224),
        textSecondary = Color(0xFF6B425E),
        textMuted = Color(0xFF9C7290)
    ),
    ZaraHomePalette(
        key = "blue",
        displayName = "Sky Blue",
        swatchColor = Color(0xFF3B82F6),
        bgTop = Color(0xFFEDF4FF),
        bgMid = Color(0xFFE2EEFF),
        bgBottom = Color(0xFFD5E5FF),
        surface = Color(0xFFF6FAFF),
        surfaceElevated = Color(0xFFFFFFFF),
        surfaceSoftTint = Color(0xFFDCEBFF),
        borderLight = Color(0xFFFFFFFF),
        shadowTint = Color(0xFFB5CBEF),
        primaryAccent = Color(0xFF3B82F6),
        primaryAccentDeep = Color(0xFF2563EB),
        secondaryGlow = Color(0xFF7CB8FF),
        textPrimary = Color(0xFF152238),
        textSecondary = Color(0xFF4F6482),
        textMuted = Color(0xFF8396B2)
    ),
    ZaraHomePalette(
        key = "lavender",
        displayName = "Royal Lavender",
        swatchColor = Color(0xFF8B5CF6),
        bgTop = Color(0xFFF5F0FF),
        bgMid = Color(0xFFECE2FF),
        bgBottom = Color(0xFFE1D2FF),
        surface = Color(0xFFFAF7FF),
        surfaceElevated = Color(0xFFFFFFFF),
        surfaceSoftTint = Color(0xFFE7DAFF),
        borderLight = Color(0xFFFFFFFF),
        shadowTint = Color(0xFFC4B0F0),
        primaryAccent = Color(0xFF8B5CF6),
        primaryAccentDeep = Color(0xFF7C3AED),
        secondaryGlow = Color(0xFFC084FC),
        textPrimary = Color(0xFF1E1336),
        textSecondary = Color(0xFF5A457A),
        textMuted = Color(0xFF8D7AA8)
    ),
    ZaraHomePalette(
        key = "mint",
        displayName = "Mint Dew",
        swatchColor = Color(0xFF10B981),
        bgTop = Color(0xFFECFFF7),
        bgMid = Color(0xFFDCFCEB),
        bgBottom = Color(0xFFC8F7E0),
        surface = Color(0xFFF5FFFA),
        surfaceElevated = Color(0xFFFFFFFF),
        surfaceSoftTint = Color(0xFFD1FAE5),
        borderLight = Color(0xFFFFFFFF),
        shadowTint = Color(0xFFA2DFC2),
        primaryAccent = Color(0xFF10B981),
        primaryAccentDeep = Color(0xFF059669),
        secondaryGlow = Color(0xFF6EE7B7),
        textPrimary = Color(0xFF0E2920),
        textSecondary = Color(0xFF3B6B5B),
        textMuted = Color(0xFF6E998B)
    ),
    ZaraHomePalette(
        key = "dark",
        displayName = "Midnight Rose",
        swatchColor = Color(0xFFF43F5E),
        bgTop = Color(0xFF0D0B14),
        bgMid = Color(0xFF161124),
        bgBottom = Color(0xFF0F0C1B),
        surface = Color(0xFF1C172B),
        surfaceElevated = Color(0xFF251F38),
        surfaceSoftTint = Color(0xFF2B1C35),
        borderLight = Color(0xFF3D2E54),
        shadowTint = Color(0xFF050408),
        primaryAccent = Color(0xFFF43F5E),
        primaryAccentDeep = Color(0xFFE11D48),
        secondaryGlow = Color(0xFFFB7185),
        textPrimary = Color(0xFFF8F2FA),
        textSecondary = Color(0xFFCBB6D4),
        textMuted = Color(0xFF937DA1),
        isDark = true
    )
)

fun resolveZaraHomePalette(key: String): ZaraHomePalette {
    return ZARA_THEME_PALETTES.firstOrNull { it.key == key } ?: ZARA_THEME_PALETTES.first()
}
