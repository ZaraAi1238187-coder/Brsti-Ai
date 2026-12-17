package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.content.Intent
import android.graphics.Path
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference

/**
 * Hands-Free Phone Control Accessibility Service for Zara Ai:
 * Strictly user-enabled via Android Settings -> Accessibility -> Zara Ai.
 * Enables real voice-controlled phone navigation across any app:
 *  - Scroll Down / Scroll Up (e.g. YouTube, Reels, Chrome, WhatsApp)
 *  - Instant Screen Lock (API 28+ GLOBAL_ACTION_LOCK_SCREEN)
 *  - Go Home / Go Back / Recents / Notification Shade / Screenshot
 */
class ZaraPhoneControlAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instanceRef = WeakReference(this)
        _isConnectedFlow.value = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Zero passive text scraping — only executes explicit user voice gestures!
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onUnbind(intent: Intent?): Boolean {
        if (instanceRef?.get() === this) {
            instanceRef = null
        }
        _isConnectedFlow.value = false
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (instanceRef?.get() === this) {
            instanceRef = null
        }
        _isConnectedFlow.value = false
        super.onDestroy()
    }

    private fun performSwipeGesture(
        startXFraction: Float,
        startYFraction: Float,
        endXFraction: Float,
        endYFraction: Float,
        durationMs: Long = 340L
    ): Boolean {
        val dm = resources.displayMetrics
        val w = dm.widthPixels.toFloat().coerceAtLeast(360f)
        val h = dm.heightPixels.toFloat().coerceAtLeast(640f)
        val path = Path().apply {
            moveTo(w * startXFraction, h * startYFraction)
            lineTo(w * endXFraction, h * endYFraction)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return dispatchGesture(gesture, null, null)
    }

    companion object {
        @Volatile
        private var instanceRef: WeakReference<ZaraPhoneControlAccessibilityService>? = null

        private val _isConnectedFlow = MutableStateFlow(false)
        val isConnectedFlow: StateFlow<Boolean> = _isConnectedFlow.asStateFlow()

        fun isConnected(): Boolean = instanceRef?.get() != null

        fun openAccessibilitySettings(context: Context): Boolean {
            return try {
                val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
                true
            } catch (_: Exception) {
                false
            }
        }

        /** Scrolls page DOWN (finger swipes upward from bottom to top) across ANY open app! */
        fun scrollDown(): Boolean {
            val svc = instanceRef?.get() ?: return false
            return svc.performSwipeGesture(
                startXFraction = 0.50f,
                startYFraction = 0.76f,
                endXFraction = 0.50f,
                endYFraction = 0.24f,
                durationMs = 340L
            )
        }

        /** Scrolls page UP (finger swipes downward from top to bottom) across ANY open app! */
        fun scrollUp(): Boolean {
            val svc = instanceRef?.get() ?: return false
            return svc.performSwipeGesture(
                startXFraction = 0.50f,
                startYFraction = 0.26f,
                endXFraction = 0.50f,
                endYFraction = 0.78f,
                durationMs = 340L
            )
        }

        /** Locks the phone screen immediately using official Android API 28+ global action! */
        fun lockPhoneScreen(): Boolean {
            val svc = instanceRef?.get() ?: return false
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                svc.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
            } else {
                false
            }
        }

        fun goHome(): Boolean {
            val svc = instanceRef?.get() ?: return false
            return svc.performGlobalAction(GLOBAL_ACTION_HOME)
        }

        fun goBack(): Boolean {
            val svc = instanceRef?.get() ?: return false
            return svc.performGlobalAction(GLOBAL_ACTION_BACK)
        }

        fun openRecents(): Boolean {
            val svc = instanceRef?.get() ?: return false
            return svc.performGlobalAction(GLOBAL_ACTION_RECENTS)
        }

        fun openNotifications(): Boolean {
            val svc = instanceRef?.get() ?: return false
            return svc.performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
        }

        fun takeScreenshot(): Boolean {
            val svc = instanceRef?.get() ?: return false
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                svc.performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)
            } else {
                false
            }
        }
    }
}
