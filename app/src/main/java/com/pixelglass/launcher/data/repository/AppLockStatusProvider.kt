package com.pixelglass.launcher.data.repository

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.os.UserHandle
import android.os.UserManager

/**
 * Integrates with Android 17's Private Space / App Lock profile status and provides
 * system device-credential confirmation for opening the Hidden & Locked apps vault.
 */
class AppLockStatusProvider(
    private val context: Context,
) {
    private val keyguardManager = context.getSystemService(KeyguardManager::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)
    private val launcherApps = context.getSystemService(LauncherApps::class.java)

    fun isDeviceSecured(): Boolean =
        runCatching { keyguardManager?.isDeviceSecure == true }.getOrDefault(false)

    @Suppress("DEPRECATION")
    fun createUnlockVaultIntent(title: String = "Hidden & Locked Apps"): Intent? {
        val km = keyguardManager ?: return null
        if (!km.isDeviceSecure) return null
        return runCatching {
            km.createConfirmDeviceCredentialIntent(
                title,
                "Confirm your device lock to view hidden or locked apps",
            )
        }.getOrNull()
    }

    fun isProfileLocked(userHandle: UserHandle): Boolean {
        val um = userManager ?: return false
        val la = launcherApps ?: return false
        val info = runCatching { la.getLauncherUserInfo(userHandle) }.getOrNull() ?: return false
        val isPrivate = info.userType == UserManager.USER_TYPE_PROFILE_PRIVATE
        return isPrivate && runCatching { um.isQuietModeEnabled(userHandle) }.getOrDefault(false)
    }

    fun getPrivateSpaceSettingsIntentSender() = if (android.os.Build.VERSION.SDK_INT >= 36) {
        runCatching { launcherApps?.privateSpaceSettingsIntent }.getOrNull()
    } else {
        null
    }
}
