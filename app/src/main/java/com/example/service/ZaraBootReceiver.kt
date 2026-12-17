package com.example.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.DeviceTelemetryHelper
import com.example.data.ZaraPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val BOOT_TAG = "ZaraBootReceiver"

/**
 * Keeps Zara Ai's 24×7 background assistant resilient across phone restarts & app updates.
 * - On Android <= 13: auto-restarts ZaraFloatingOverlayService immediately after boot.
 * - On Android 14+ (where Android OS restricts starting a microphone FGS directly from BOOT_COMPLETED):
 *   gracefully attempts start and posts a 1-tap reconnect reminder so opening Zara Ai once
 *   instantly restores 24×7 online & offline voice connection.
 */
class ZaraBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED &&
            action != "android.intent.action.QUICKBOOT_POWERON"
        ) {
            return
        }

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = ZaraPreferences(appContext)
                val alwaysOn = runCatching { prefs.alwaysActive24x7Flow.first() }.getOrDefault(true)
                val overlayOn = runCatching { prefs.floatingOverlayEnabledFlow.first() }.getOrDefault(false)
                val hasMic = ContextCompat.checkSelfPermission(
                    appContext,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED

                if (!alwaysOn || !hasMic) return@launch

                val lang = runCatching { prefs.appLanguageFlow.first() }.getOrDefault("bn")
                val gfMode = runCatching { prefs.girlfriendModeFlow.first() }.getOrDefault(false)
                val preset = runCatching {
                    prefs.ensurePerDeviceDefaultVoice(DeviceTelemetryHelper.getStableDeviceId(appContext))
                }.getOrDefault("nanachan")
                val style = runCatching { prefs.edgeLightingStyleFlow.first() }.getOrDefault("rainbow")
                val elKey = runCatching { prefs.elevenLabsApiKeyFlow.first() }.getOrDefault("")
                val geminiKey = runCatching { prefs.userGeminiApiKeyFlow.first() }.getOrDefault("")

                var started = false
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    try {
                        ZaraFloatingOverlayService.start(
                            context = appContext,
                            styleKey = style,
                            showOverlay = overlayOn,
                            wakeWordEnabled = true,
                            languageCode = lang,
                            girlfriendMode = gfMode,
                            voicePresetKey = preset,
                            isTrialExpired = false,
                            elevenLabsApiKey = elKey,
                            elevenLabsVoiceId = "",
                            geminiApiKey = geminiKey
                        )
                        started = true
                    } catch (e: Exception) {
                        Log.w(BOOT_TAG, "Could not start service directly on boot: ${e.message}")
                    }
                }

                if (!started) {
                    postReconnectNotification(appContext)
                }
            } catch (e: Exception) {
                Log.w(BOOT_TAG, "Boot restore error: ${e.message}")
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun postReconnectNotification(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                BOOT_CHANNEL_ID,
                "Brsti Ai Auto Reconnect",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            manager.createNotificationChannel(channel)
        }
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            901,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, BOOT_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Brsti Ai প্রস্তুত আছে")
            .setContentText("ফোন রিস্টার্ট হয়েছে — একবার ওপেন করলেই বৃষ্টি ২৪×৭ কানেক্ট থাকবে।")
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .build()
        manager.notify(BOOT_NOTIFICATION_ID, notification)
    }

    companion object {
        const val BOOT_CHANNEL_ID = "zara_boot_reconnect_channel"
        const val BOOT_NOTIFICATION_ID = 4249
    }
}
