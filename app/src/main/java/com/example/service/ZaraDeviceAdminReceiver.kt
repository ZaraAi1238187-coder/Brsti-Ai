package com.example.service

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent

/**
 * Android DeviceAdminReceiver strictly for user-authorized screen locking (`force-lock`).
 * Never bypasses PIN, password, fingerprint, or biometric unlock.
 */
class ZaraDeviceAdminReceiver : DeviceAdminReceiver() {

    companion object {
        fun componentName(context: Context): ComponentName =
            ComponentName(context.applicationContext, ZaraDeviceAdminReceiver::class.java)

        fun isLockAdminActive(context: Context): Boolean {
            return try {
                val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
                    ?: return false
                dpm.isAdminActive(componentName(context))
            } catch (_: Exception) {
                false
            }
        }

        fun tryLockScreenNow(context: Context): Boolean {
            return try {
                val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
                    ?: return false
                if (dpm.isAdminActive(componentName(context))) {
                    dpm.lockNow()
                    true
                } else {
                    false
                }
            } catch (_: Exception) {
                false
            }
        }

        fun requestLockAdminIntent(context: Context): Intent {
            return Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, componentName(context))
                putExtra(
                    DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                    "Allow Brsti Ai to lock your screen when you say 'Lock phone'. Brsti never bypasses your lock screen PIN or biometrics."
                )
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }
}
