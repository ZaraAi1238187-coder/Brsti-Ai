package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DeviceTelemetryHelper
import com.example.data.HindiVoiceController
import com.example.data.ZaraPreferences
import com.example.ui.ZaraAppOrbitScreen
import com.example.ui.resolveZaraHomePalette
import com.example.ui.theme.ZaraAiTheme
import androidx.compose.runtime.LaunchedEffect

/**
 * Real Android HOME Launcher Activity for Zara Ai Galaxy Orbit Launcher.
 * Users can select "Zara Galaxy Launcher" in Android's Default Home App settings so pressing
 * the system Home button opens this live animated cosmic galaxy with real installed apps!
 */
class ZaraGalaxyLauncherActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb())
        )

        setContent {
            val preferences = remember { ZaraPreferences(applicationContext) }
            val voiceController = remember { HindiVoiceController(applicationContext) }
            val themeKey by preferences.homeThemeColorFlow.collectAsStateWithLifecycle(initialValue = "midnight_violet")
            val appLanguage by preferences.appLanguageFlow.collectAsStateWithLifecycle(initialValue = "bn")
            val uiLanguage by preferences.uiLanguageFlow.collectAsStateWithLifecycle(initialValue = "bn")
            val voicePresetKey by preferences.voicePresetFlow.collectAsStateWithLifecycle(initialValue = "nanachan")
            val userGeminiKey by preferences.userGeminiApiKeyFlow.collectAsStateWithLifecycle(initialValue = "")
            val elevenLabsKey by preferences.elevenLabsApiKeyFlow.collectAsStateWithLifecycle(initialValue = "")
            val girlfriendMode by preferences.girlfriendModeFlow.collectAsStateWithLifecycle(initialValue = false)
            val autoSpeak by preferences.autoSpeakHindiFlow.collectAsStateWithLifecycle(initialValue = true)
            val palette = remember(themeKey) { resolveZaraHomePalette(themeKey) }

            LaunchedEffect(Unit) {
                preferences.ensurePerDeviceDefaultVoice(DeviceTelemetryHelper.getStableDeviceId(applicationContext))
            }

            LaunchedEffect(appLanguage, voicePresetKey, userGeminiKey, elevenLabsKey, girlfriendMode) {
                voiceController.configureGeminiApiKey(userGeminiKey)
                voiceController.configureElevenLabs(elevenLabsKey, "")
                voiceController.applyVoicePreset(voicePresetKey)
                voiceController.setLanguage(appLanguage)
                voiceController.setGirlfriendMode(girlfriendMode)
            }

            DisposableEffect(voiceController) {
                onDispose { voiceController.release() }
            }

            ZaraAiTheme {
                ZaraAppOrbitScreen(
                    palette = palette,
                    customCharacterPath = null,
                    isHomeLauncherMode = true,
                    uiLanguage = uiLanguage,
                    onSpeak = { line ->
                        if (autoSpeak) voiceController.speakHindi(line)
                    },
                    onOpenZaraAssistant = {
                        val openMain = Intent(this, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        }
                        startActivity(openMain)
                    },
                    onBack = {
                        // In HOME launcher mode, open Zara Assistant cleanly instead of exiting
                        val openMain = Intent(this, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        }
                        startActivity(openMain)
                    }
                )
            }
        }
    }
}
