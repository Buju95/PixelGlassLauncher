package com.pixelglass.launcher

import com.pixelglass.launcher.data.model.AppCategory
import com.pixelglass.launcher.data.model.AppEntry
import com.pixelglass.launcher.data.model.QuickContact
import com.pixelglass.launcher.data.model.WidgetPlacement
import com.pixelglass.launcher.system.SystemIntents
import com.pixelglass.launcher.ui.components.computeTargetSlotIndex
import com.pixelglass.launcher.ui.screens.filterQuickContacts
import com.pixelglass.launcher.ui.screens.rankAppSearch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherLogicTest {
    private fun fakeApp(label: String, pkg: String): AppEntry = AppEntry(
        componentKey = "$pkg/.Main",
        packageName = pkg,
        activityName = "$pkg.Main",
        userSerialNumber = 0L,
        userHandle = null,
        label = label,
        category = AppCategory.OTHER,
    )

    @Test
    fun widgetPlacementClampsCoordinatesAndSpansWithinGrid() {
        val oversized = WidgetPlacement(appWidgetId = 1, col = 4, row = 4, spanCols = 7, spanRows = 6)
        val clamped = oversized.clampedToGrid(columns = 5, rows = 5)
        assertEquals(5, clamped.spanCols)
        assertEquals(5, clamped.spanRows)
        assertEquals(0, clamped.col)
        assertEquals(0, clamped.row)

        val rightEdge = WidgetPlacement(appWidgetId = 2, col = 4, row = 3, spanCols = 3, spanRows = 2)
            .clampedToGrid(columns = 5, rows = 5)
        assertEquals(2, rightEdge.col)
        assertEquals(3, rightEdge.row)
    }

    @Test
    fun dockReorderSlotComputationClampsProperly() {
        assertEquals(0, computeTargetSlotIndex(currentSlot = 0, dragDeltaPx = -500f, slotWidthPx = 100f, itemCount = 5))
        assertEquals(2, computeTargetSlotIndex(currentSlot = 0, dragDeltaPx = 190f, slotWidthPx = 100f, itemCount = 5))
        assertEquals(4, computeTargetSlotIndex(currentSlot = 2, dragDeltaPx = 600f, slotWidthPx = 100f, itemCount = 5))
        assertEquals(1, computeTargetSlotIndex(currentSlot = 1, dragDeltaPx = 20f, slotWidthPx = 100f, itemCount = 5))
        assertEquals(0, computeTargetSlotIndex(currentSlot = 0, dragDeltaPx = 100f, slotWidthPx = 0f, itemCount = 5))
    }

    @Test
    fun universalSearchRanksExactThenPrefixThenContainsThenPackage() {
        val apps = listOf(
            fakeApp("Utilities Hub", "com.note.utils"),
            fakeApp("Keynote", "com.apple.keynote"),
            fakeApp("Notebook Pro", "com.example.notebook"),
            fakeApp("Notes", "com.google.notes"),
            fakeApp("Note", "com.simple.note"),
        )
        val ranked = rankAppSearch(apps, "note").map { it.label }
        assertEquals(
            listOf("Note", "Notebook Pro", "Notes", "Keynote", "Utilities Hub"),
            ranked,
        )
    }

    @Test
    fun quickContactFilterMatchesNamePhoneAndEmail() {
        val contacts = listOf(
            QuickContact("k1", "Maya Lin", "555-0142", "maya@example.com"),
            QuickContact("k2", "Alex Rivera", "555-0199", "alex@work.dev"),
        )
        assertEquals(listOf("Maya Lin"), filterQuickContacts(contacts, "0142").map { it.displayName })
        assertEquals(listOf("Alex Rivera"), filterQuickContacts(contacts, "work.dev").map { it.displayName })
        assertEquals(2, filterQuickContacts(contacts, "").size)
    }

    @Test
    fun splitShadeDetectionUsesPixel11ProDisplayWidthCorrectly() {
        val width = 1280f
        assertFalse(SystemIntents.isRightShadeRegion(touchStartX = 120f, screenWidthPx = width))
        assertFalse(SystemIntents.isRightShadeRegion(touchStartX = 639f, screenWidthPx = width))
        assertTrue(SystemIntents.isRightShadeRegion(touchStartX = 640f, screenWidthPx = width))
        assertTrue(SystemIntents.isRightShadeRegion(touchStartX = 1120f, screenWidthPx = width))
        assertFalse(SystemIntents.isRightShadeRegion(touchStartX = 100f, screenWidthPx = 0f))
    }
}
