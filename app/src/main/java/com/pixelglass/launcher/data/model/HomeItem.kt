package com.pixelglass.launcher.data.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Immutable
@Serializable
data class HomeFolder(
    val id: String,
    val title: String,
    val appKeys: List<String>,
)

@Immutable
@Serializable
data class CustomDrawerFolder(
    val id: String,
    val title: String,
    val appKeys: List<String>,
)

@Immutable
@Serializable
data class WidgetPlacement(
    val appWidgetId: Int,
    /** -1 = left-most custom widget page, 0 = main home page */
    val pageIndex: Int = 0,
    val col: Int = 0,
    val row: Int = 0,
    val spanCols: Int = 4,
    val spanRows: Int = 2,
    val zOrder: Int = 0,
) {
    fun clampedToGrid(columns: Int, rows: Int): WidgetPlacement {
        val safeCols = columns.coerceAtLeast(1)
        val safeRows = rows.coerceAtLeast(1)
        val newSpanCols = spanCols.coerceIn(1, safeCols)
        val newSpanRows = spanRows.coerceIn(1, safeRows)
        return copy(
            col = col.coerceIn(0, safeCols - newSpanCols),
            row = row.coerceIn(0, safeRows - newSpanRows),
            spanCols = newSpanCols,
            spanRows = newSpanRows,
        )
    }
}
