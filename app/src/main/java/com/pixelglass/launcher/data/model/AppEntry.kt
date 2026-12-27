package com.pixelglass.launcher.data.model

import android.os.UserHandle
import androidx.compose.runtime.Immutable

enum class AppCategory(val displayName: String) {
    ALL("All"),
    COMMUNICATION("Communication"),
    SOCIAL("Social"),
    MEDIA("Media"),
    PRODUCTIVITY("Productivity"),
    UTILITIES("Utilities"),
    GAMES("Games"),
    OTHER("Other"),
}

@Immutable
data class AppEntry(
    val componentKey: String,
    val packageName: String,
    val activityName: String,
    val userSerialNumber: Long,
    val userHandle: UserHandle? = null,
    val label: String,
    val category: AppCategory,
    val isSuspended: Boolean = false,
    val isPrivateProfile: Boolean = false,
    val isSystemLocked: Boolean = false,
) {
    val stableKey: String
        get() = "$componentKey:$userSerialNumber"
}
