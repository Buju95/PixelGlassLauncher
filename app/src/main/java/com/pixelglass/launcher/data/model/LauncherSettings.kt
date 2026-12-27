package com.pixelglass.launcher.data.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

@Serializable
enum class GlassIntensity(val label: String, val surfaceAlpha: Float, val refractionStrength: Float, val blurRadiusDp: Float) {
    SUBTLE("Subtle", 0.24f, 0.35f, 14f),
    BALANCED("Balanced", 0.34f, 0.65f, 22f),
    CRYSTAL("Crystal", 0.44f, 0.92f, 30f),
}

@Serializable
enum class AccentHueOverride(val label: String, val seedColorArgb: Long) {
    SYSTEM_DYNAMIC("System Dynamic", 0x00000000L),
    PIXEL_BLUE("Pixel Blue", 0xFF4C8DF6L),
    SAGE("Sage", 0xFF6EA185L),
    VIOLET("Violet", 0xFF9B72CBL),
    CORAL("Coral", 0xFFE57A63L),
    ROSE("Rose", 0xFFD96A93L),
}

@Serializable
enum class SearchBehavior(val label: String, val hint: String) {
    UNIVERSAL_LOCAL("Universal Search", "Search apps, contacts & web"),
    GOOGLE_APP("Google App", "Search with Google"),
    GEMINI_OVERLAY("Gemini", "Ask Gemini"),
}

@Serializable
enum class SwipeDownAction(val label: String) {
    SPLIT_NOTIFICATIONS_QS("Split Shade (Left: Notifs · Right: QS)"),
    NOTIFICATIONS("Notifications Shade"),
    SEARCH("Universal Search"),
    NONE("Disabled"),
}

@Serializable
enum class LeftPageMode(val label: String) {
    DISABLED("Disabled"),
    CUSTOM_WIDGET_PAGE("Custom Widget Page"),
    DISCOVER_SHORTCUT("Discover Shortcut"),
}

@Serializable
enum class DrawerTabMode(val label: String) {
    CATEGORY_TABS("Category Tabs"),
    CUSTOM_FOLDERS("Custom Folders"),
    ALL_ONLY("All Apps Only"),
}

@Immutable
@Serializable
data class LauncherSettings(
    // Grid & icons
    val homeColumns: Int = 5,
    val homeRows: Int = 5,
    val drawerColumns: Int = 5,
    val iconScale: Float = 1.0f,
    val showHomeLabels: Boolean = true,
    val showDockLabels: Boolean = false,
    val showDrawerLabels: Boolean = true,
    val iconPackPackage: String? = null,
    val forceMonochromeIcons: Boolean = false,
    // Dock & Gemini search
    val dockCapacity: Int = 5,
    val enableDockPagination: Boolean = true,
    val searchBehavior: SearchBehavior = SearchBehavior.UNIVERSAL_LOCAL,
    // Home layout
    val showAtAGlance: Boolean = true,
    val leftPageMode: LeftPageMode = LeftPageMode.DISABLED,
    val reducedWidgetPadding: Boolean = true,
    val folderGridSize: Int = 3,
    val coverFolderBehavior: Boolean = true,
    // Drawer & privacy
    val drawerTabMode: DrawerTabMode = DrawerTabMode.CATEGORY_TABS,
    val hiddenPackages: Set<String> = emptySet(),
    val showLockedAppsInDrawer: Boolean = false,
    // Gestures
    val doubleTapToLock: Boolean = true,
    val swipeDownAction: SwipeDownAction = SwipeDownAction.SPLIT_NOTIFICATIONS_QS,
    val swipeUpForDrawer: Boolean = true,
    // Theme & glass
    val glassIntensity: GlassIntensity = GlassIntensity.BALANCED,
    val accentHueOverride: AccentHueOverride = AccentHueOverride.SYSTEM_DYNAMIC,
)
