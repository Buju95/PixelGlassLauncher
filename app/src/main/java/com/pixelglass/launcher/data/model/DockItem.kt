package com.pixelglass.launcher.data.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Immutable
@Serializable
data class DockItem(
    val componentKey: String,
    val packageName: String,
    val userSerialNumber: Long = 0L,
    val slotIndex: Int,
)
