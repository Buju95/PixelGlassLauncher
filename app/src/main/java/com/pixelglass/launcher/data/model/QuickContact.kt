package com.pixelglass.launcher.data.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

/**
 * Persisted contact snippet explicitly shared by the user via Android 17's
 * permission-free, session-only Contacts Picker ([android.provider.ContactsPickerSessionContract]).
 * Never requires READ_CONTACTS permission.
 */
@Immutable
@Serializable
data class QuickContact(
    val lookupKey: String,
    val displayName: String,
    val phoneNumber: String? = null,
    val email: String? = null,
)
