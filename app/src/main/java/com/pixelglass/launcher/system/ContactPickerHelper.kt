package com.pixelglass.launcher.system

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.provider.ContactsPickerSessionContract
import com.pixelglass.launcher.data.model.QuickContact

/**
 * Privacy-preserving contact integration using Android 17's session-only Contacts Picker
 * ([ContactsPickerSessionContract]). Requires ZERO `READ_CONTACTS` permission.
 */
object ContactPickerHelper {
    fun buildPickerIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= 37) {
            Intent(ContactsPickerSessionContract.ACTION_PICK_CONTACTS).apply {
                putStringArrayListExtra(
                    ContactsPickerSessionContract.EXTRA_PICK_CONTACTS_REQUESTED_DATA_FIELDS,
                    arrayListOf(
                        ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE,
                        ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE,
                    ),
                )
                putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                putExtra(ContactsPickerSessionContract.EXTRA_PICK_CONTACTS_SELECTION_LIMIT, 20)
            }
        } else {
            Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
        }
    }

    /**
     * Parses a session URI returned by Android 17's Contacts Picker.
     *
     * IMPORTANT: Session URIs throw if custom `selection` or `selectionArgs` are supplied,
     * so we strictly pass `null, null, null` to `contentResolver.query`.
     */
    fun readSessionContacts(context: Context, sessionUri: Uri): List<QuickContact> {
        val projection = arrayOf(
            ContactsContract.Data.LOOKUP_KEY,
            ContactsContract.Data.DISPLAY_NAME_PRIMARY,
            ContactsContract.Data.MIMETYPE,
            ContactsContract.Data.DATA1,
        )
        val grouped = LinkedHashMap<String, MutableContactBuilder>()

        runCatching {
            context.contentResolver.query(sessionUri, projection, null, null, null)?.use { cursor ->
                val lookupIdx = cursor.getColumnIndex(ContactsContract.Data.LOOKUP_KEY)
                val nameIdx = cursor.getColumnIndex(ContactsContract.Data.DISPLAY_NAME_PRIMARY)
                val mimeIdx = cursor.getColumnIndex(ContactsContract.Data.MIMETYPE)
                val dataIdx = cursor.getColumnIndex(ContactsContract.Data.DATA1)

                while (cursor.moveToNext()) {
                    val lookup = if (lookupIdx >= 0) cursor.getString(lookupIdx) else null
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx) else null
                    val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) else null
                    val value = if (dataIdx >= 0) cursor.getString(dataIdx) else null

                    val key = lookup?.takeIf { it.isNotBlank() } ?: name ?: continue
                    val builder = grouped.getOrPut(key) {
                        MutableContactBuilder(
                            lookupKey = key,
                            displayName = name?.takeIf { it.isNotBlank() } ?: "Contact",
                        )
                    }
                    when (mime) {
                        ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE -> {
                            if (builder.phoneNumber == null && !value.isNullOrBlank()) {
                                builder.phoneNumber = value.trim()
                            }
                        }
                        ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE -> {
                            if (builder.email == null && !value.isNullOrBlank()) {
                                builder.email = value.trim()
                            }
                        }
                        else -> {
                            if (builder.phoneNumber == null && !value.isNullOrBlank() && value.any { it.isDigit() }) {
                                builder.phoneNumber = value.trim()
                            }
                        }
                    }
                }
            }
        }

        // Persist immediately; session URI read grants expire on process death.
        return grouped.values.map { it.build() }
    }

    private class MutableContactBuilder(
        val lookupKey: String,
        val displayName: String,
        var phoneNumber: String? = null,
        var email: String? = null,
    ) {
        fun build() = QuickContact(
            lookupKey = lookupKey,
            displayName = displayName,
            phoneNumber = phoneNumber,
            email = email,
        )
    }
}
