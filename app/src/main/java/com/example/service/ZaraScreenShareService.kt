package com.example.service

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.util.DisplayMetrics
import android.util.Log
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Android 14/15/16 compliant MediaProjection Foreground Service for Zara Ai Live Video Call Screen Share.
 * Captures scaled real screen bitmaps so Zara can literally see the user's phone screen and guide them live!
 */
class ZaraScreenShareService : Service() {

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var captureThread: HandlerThread? = null
    private var captureHandler: Handler? = null
    private var lastFramePushMs: Long = 0L

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            super.onStop()
            stopCaptureAndSelf()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopCaptureAndSelf()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
                val dataIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(EXTRA_RESULT_DATA)
                }

                if (resultCode != Activity.RESULT_OK || dataIntent == null) {
                    stopCaptureAndSelf()
                    return START_NOT_STICKY
                }

                // Android 14+ requires starting foreground with FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                // BEFORE calling MediaProjectionManager.getMediaProjection().
                startForegroundWithProjectionType()
                startScreenCapture(resultCode, dataIntent)
            }
        }
        return START_NOT_STICKY
    }

    private fun startForegroundWithProjectionType() {
        ensureNotificationChannel()
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            301,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = Intent(this, ZaraScreenShareService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPending = PendingIntent.getService(
            this,
            302,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Brsti Ai — Live Screen Share")
            .setContentText("Brsti tumhari screen dekh sakti hai. Tap to return to video call.")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openPending)
            .addAction(0, "Stop Share", stopPending)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun startScreenCapture(resultCode: Int, dataIntent: Intent) {
        try {
            releaseCaptureResources()
            val mgr = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
                ?: run {
                    stopCaptureAndSelf()
                    return
                }

            val projection = mgr.getMediaProjection(resultCode, dataIntent)
            if (projection == null) {
                stopCaptureAndSelf()
                return
            }
            mediaProjection = projection

            val thread = HandlerThread("ZaraScreenCapture").apply { start() }
            captureThread = thread
            val handler = Handler(thread.looper)
            captureHandler = handler

            // Required on Android 14+ before creating a VirtualDisplay
            projection.registerCallback(projectionCallback, handler)

            val metrics = DisplayMetrics()
            val wm = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            @Suppress("DEPRECATION")
            wm?.defaultDisplay?.getRealMetrics(metrics)
            val rawW = metrics.widthPixels.coerceAtLeast(360)
            val rawH = metrics.heightPixels.coerceAtLeast(640)
            val density = metrics.densityDpi.coerceAtLeast(160)

            // Scale down nicely to max 540px wide to stay crisp, fast, and memory-safe
            val scale = (540f / rawW.toFloat()).coerceAtMost(1f)
            val capW = (rawW * scale).toInt().coerceAtLeast(240)
            val capH = (rawH * scale).toInt().coerceAtLeast(420)

            val reader = ImageReader.newInstance(capW, capH, PixelFormat.RGBA_8888, 2)
            imageReader = reader
            reader.setOnImageAvailableListener({ r ->
                val img = try {
                    r.acquireLatestImage()
                } catch (_: Exception) {
                    null
                } ?: return@setOnImageAvailableListener

                try {
                    val now = System.currentTimeMillis()
                    if (now - lastFramePushMs >= 900L) {
                        lastFramePushMs = now
                        val plane = img.planes.firstOrNull() ?: return@setOnImageAvailableListener
                        val buffer = plane.buffer
                        val pixelStride = plane.pixelStride
                        val rowStride = plane.rowStride
                        val rowPadding = rowStride - pixelStride * capW
                        val rawBitmap = Bitmap.createBitmap(
                            capW + rowPadding / pixelStride,
                            capH,
                            Bitmap.Config.ARGB_8888
                        )
                        rawBitmap.copyPixelsFromBuffer(buffer)
                        val cropped = if (rawBitmap.width > capW) {
                            Bitmap.createBitmap(rawBitmap, 0, 0, capW, capH).also {
                                rawBitmap.recycle()
                            }
                        } else {
                            rawBitmap
                        }
                        _latestScreenBitmap.value = cropped
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Frame decode skipped", e)
                } finally {
                    try {
                        img.close()
                    } catch (_: Exception) {
                    }
                }
            }, handler)

            virtualDisplay = projection.createVirtualDisplay(
                "ZaraLiveScreenShare",
                capW,
                capH,
                density,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader.surface,
                null,
                handler
            )
            _isSharing.value = true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start MediaProjection screen capture", e)
            stopCaptureAndSelf()
        }
    }

    private fun releaseCaptureResources() {
        _isSharing.value = false
        try {
            virtualDisplay?.release()
        } catch (_: Exception) {
        }
        virtualDisplay = null

        try {
            imageReader?.setOnImageAvailableListener(null, null)
            imageReader?.close()
        } catch (_: Exception) {
        }
        imageReader = null

        try {
            mediaProjection?.unregisterCallback(projectionCallback)
            mediaProjection?.stop()
        } catch (_: Exception) {
        }
        mediaProjection = null

        try {
            captureThread?.quitSafely()
        } catch (_: Exception) {
        }
        captureThread = null
        captureHandler = null
        _latestScreenBitmap.value = null
    }

    private fun stopCaptureAndSelf() {
        releaseCaptureResources()
        try {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {
        }
        stopSelf()
    }

    override fun onDestroy() {
        releaseCaptureResources()
        super.onDestroy()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Brsti Live Screen Share",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Active while sharing your phone screen with Brsti Ai"
            }
            nm.createNotificationChannel(channel)
        }
    }

    companion object {
        private const val TAG = "ZaraScreenShareSvc"
        private const val CHANNEL_ID = "zara_screen_share_channel"
        private const val NOTIFICATION_ID = 7742
        private const val ACTION_START = "com.example.zara.SCREEN_SHARE_START"
        private const val ACTION_STOP = "com.example.zara.SCREEN_SHARE_STOP"
        private const val EXTRA_RESULT_CODE = "result_code"
        private const val EXTRA_RESULT_DATA = "result_data"

        private val _isSharing = MutableStateFlow(false)
        val isSharing: StateFlow<Boolean> = _isSharing.asStateFlow()

        private val _latestScreenBitmap = MutableStateFlow<Bitmap?>(null)
        val latestScreenBitmap: StateFlow<Bitmap?> = _latestScreenBitmap.asStateFlow()

        fun start(context: Context, resultCode: Int, data: Intent) {
            val intent = Intent(context, ZaraScreenShareService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_RESULT_CODE, resultCode)
                putExtra(EXTRA_RESULT_DATA, data)
            }
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (e: Exception) {
                Log.e(TAG, "Unable to start ZaraScreenShareService", e)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, ZaraScreenShareService::class.java).apply {
                action = ACTION_STOP
            }
            try {
                context.startService(intent)
            } catch (_: Exception) {
                _isSharing.value = false
                _latestScreenBitmap.value = null
            }
        }
    }
}
