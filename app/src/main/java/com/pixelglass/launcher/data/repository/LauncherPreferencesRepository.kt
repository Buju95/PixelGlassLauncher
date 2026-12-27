package com.pixelglass.launcher.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.pixelglass.launcher.data.model.AccentHueOverride
import com.pixelglass.launcher.data.model.CustomDrawerFolder
import com.pixelglass.launcher.data.model.DrawerTabMode
import com.pixelglass.launcher.data.model.GlassIntensity
import com.pixelglass.launcher.data.model.HomeFolder
import com.pixelglass.launcher.data.model.LauncherSettings
import com.pixelglass.launcher.data.model.LeftPageMode
import com.pixelglass.launcher.data.model.QuickContact
import com.pixelglass.launcher.data.model.SearchBehavior
import com.pixelglass.launcher.data.model.SwipeDownAction
import com.pixelglass.launcher.data.model.WidgetPlacement
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException

private val Context.launcherDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "pixel_glass_preferences",
)

/**
 * Preferences DataStore repository backing all launcher customizations, dock ordering,
 * home/drawer folders, widget placements, hidden apps, and user-shared Quick Contacts.
 */
class LauncherPreferencesRepository(
    private val context: Context,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private object Keys {
        val homeColumns = intPreferencesKey("home_columns")
        val homeRows = intPreferencesKey("home_rows")
        val drawerColumns = intPreferencesKey("drawer_columns")
        val iconScale = floatPreferencesKey("icon_scale")
        val showHomeLabels = booleanPreferencesKey("show_home_labels")
        val showDockLabels = booleanPreferencesKey("show_dock_labels")
        val showDrawerLabels = booleanPreferencesKey("show_drawer_labels")
        val iconPackPackage = stringPreferencesKey("icon_pack_package")
        val forceMonochromeIcons = booleanPreferencesKey("force_monochrome_icons")

        val dockCapacity = intPreferencesKey("dock_capacity")
        val enableDockPagination = booleanPreferencesKey("enable_dock_pagination")
        val searchBehavior = stringPreferencesKey("search_behavior")

        val showAtAGlance = booleanPreferencesKey("show_at_a_glance")
        val leftPageMode = stringPreferencesKey("left_page_mode")
        val reducedWidgetPadding = booleanPreferencesKey("reduced_widget_padding")
        val folderGridSize = intPreferencesKey("folder_grid_size")
        val coverFolderBehavior = booleanPreferencesKey("cover_folder_behavior")

        val drawerTabMode = stringPreferencesKey("drawer_tab_mode")
        val hiddenPackages = stringSetPreferencesKey("hidden_packages")
        val showLockedAppsInDrawer = booleanPreferencesKey("show_locked_apps_in_drawer")

        val doubleTapToLock = booleanPreferencesKey("double_tap_to_lock")
        val swipeDownAction = stringPreferencesKey("swipe_down_action")
        val swipeUpForDrawer = booleanPreferencesKey("swipe_up_for_drawer")

        val glassIntensity = stringPreferencesKey("glass_intensity")
        val accentHueOverride = stringPreferencesKey("accent_hue_override")

        val dockOrderJson = stringPreferencesKey("dock_order_json")
        val homeFoldersJson = stringPreferencesKey("home_folders_json")
        val customDrawerFoldersJson = stringPreferencesKey("custom_drawer_folders_json")
        val widgetPlacementsJson = stringPreferencesKey("widget_placements_json")
        val quickContactsJson = stringPreferencesKey("quick_contacts_json")
    }

    private val safePrefs: Flow<Preferences> = context.launcherDataStore.data
        .catch { e ->
            if (e is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw e
        }

    val settingsFlow: Flow<LauncherSettings> = safePrefs.map { prefs ->
        LauncherSettings(
            homeColumns = (prefs[Keys.homeColumns] ?: 5).coerceIn(4, 6),
            homeRows = (prefs[Keys.homeRows] ?: 5).coerceIn(5, 7),
            drawerColumns = (prefs[Keys.drawerColumns] ?: 5).coerceIn(4, 6),
            iconScale = (prefs[Keys.iconScale] ?: 1.0f).coerceIn(0.75f, 1.25f),
            showHomeLabels = prefs[Keys.showHomeLabels] ?: true,
            showDockLabels = prefs[Keys.showDockLabels] ?: false,
            showDrawerLabels = prefs[Keys.showDrawerLabels] ?: true,
            iconPackPackage = prefs[Keys.iconPackPackage]?.takeIf { it.isNotBlank() },
            forceMonochromeIcons = prefs[Keys.forceMonochromeIcons] ?: false,
            dockCapacity = (prefs[Keys.dockCapacity] ?: 5).coerceIn(4, 5),
            enableDockPagination = prefs[Keys.enableDockPagination] ?: true,
            searchBehavior = enumOrDefault(prefs[Keys.searchBehavior], SearchBehavior.UNIVERSAL_LOCAL),
            showAtAGlance = prefs[Keys.showAtAGlance] ?: true,
            leftPageMode = enumOrDefault(prefs[Keys.leftPageMode], LeftPageMode.DISABLED),
            reducedWidgetPadding = prefs[Keys.reducedWidgetPadding] ?: true,
            folderGridSize = (prefs[Keys.folderGridSize] ?: 3).coerceIn(2, 4),
            coverFolderBehavior = prefs[Keys.coverFolderBehavior] ?: true,
            drawerTabMode = enumOrDefault(prefs[Keys.drawerTabMode], DrawerTabMode.CATEGORY_TABS),
            hiddenPackages = prefs[Keys.hiddenPackages] ?: emptySet(),
            showLockedAppsInDrawer = prefs[Keys.showLockedAppsInDrawer] ?: false,
            doubleTapToLock = prefs[Keys.doubleTapToLock] ?: true,
            swipeDownAction = enumOrDefault(prefs[Keys.swipeDownAction], SwipeDownAction.SPLIT_NOTIFICATIONS_QS),
            swipeUpForDrawer = prefs[Keys.swipeUpForDrawer] ?: true,
            glassIntensity = enumOrDefault(prefs[Keys.glassIntensity], GlassIntensity.BALANCED),
            accentHueOverride = enumOrDefault(prefs[Keys.accentHueOverride], AccentHueOverride.SYSTEM_DYNAMIC),
        )
    }

    val dockOrderFlow: Flow<List<String>> = safePrefs.map { prefs ->
        decodeList(prefs[Keys.dockOrderJson])
    }

    val homeFoldersFlow: Flow<List<HomeFolder>> = safePrefs.map { prefs ->
        decodeList(prefs[Keys.homeFoldersJson])
    }

    val customDrawerFoldersFlow: Flow<List<CustomDrawerFolder>> = safePrefs.map { prefs ->
        decodeList(prefs[Keys.customDrawerFoldersJson])
    }

    val widgetPlacementsFlow: Flow<List<WidgetPlacement>> = safePrefs.map { prefs ->
        decodeList(prefs[Keys.widgetPlacementsJson])
    }

    val quickContactsFlow: Flow<List<QuickContact>> = safePrefs.map { prefs ->
        decodeList(prefs[Keys.quickContactsJson])
    }

    suspend fun saveSettings(settings: LauncherSettings) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.homeColumns] = settings.homeColumns.coerceIn(4, 6)
            prefs[Keys.homeRows] = settings.homeRows.coerceIn(5, 7)
            prefs[Keys.drawerColumns] = settings.drawerColumns.coerceIn(4, 6)
            prefs[Keys.iconScale] = settings.iconScale.coerceIn(0.75f, 1.25f)
            prefs[Keys.showHomeLabels] = settings.showHomeLabels
            prefs[Keys.showDockLabels] = settings.showDockLabels
            prefs[Keys.showDrawerLabels] = settings.showDrawerLabels
            if (settings.iconPackPackage.isNullOrBlank()) {
                prefs.remove(Keys.iconPackPackage)
            } else {
                prefs[Keys.iconPackPackage] = settings.iconPackPackage
            }
            prefs[Keys.forceMonochromeIcons] = settings.forceMonochromeIcons
            prefs[Keys.dockCapacity] = settings.dockCapacity.coerceIn(4, 5)
            prefs[Keys.enableDockPagination] = settings.enableDockPagination
            prefs[Keys.searchBehavior] = settings.searchBehavior.name
            prefs[Keys.showAtAGlance] = settings.showAtAGlance
            prefs[Keys.leftPageMode] = settings.leftPageMode.name
            prefs[Keys.reducedWidgetPadding] = settings.reducedWidgetPadding
            prefs[Keys.folderGridSize] = settings.folderGridSize.coerceIn(2, 4)
            prefs[Keys.coverFolderBehavior] = settings.coverFolderBehavior
            prefs[Keys.drawerTabMode] = settings.drawerTabMode.name
            prefs[Keys.hiddenPackages] = settings.hiddenPackages
            prefs[Keys.showLockedAppsInDrawer] = settings.showLockedAppsInDrawer
            prefs[Keys.doubleTapToLock] = settings.doubleTapToLock
            prefs[Keys.swipeDownAction] = settings.swipeDownAction.name
            prefs[Keys.swipeUpForDrawer] = settings.swipeUpForDrawer
            prefs[Keys.glassIntensity] = settings.glassIntensity.name
            prefs[Keys.accentHueOverride] = settings.accentHueOverride.name
        }
    }

    suspend fun saveDockOrder(keys: List<String>) {
        context.launcherDataStore.edit { it[Keys.dockOrderJson] = json.encodeToString(keys) }
    }

    suspend fun saveHomeFolders(folders: List<HomeFolder>) {
        context.launcherDataStore.edit { it[Keys.homeFoldersJson] = json.encodeToString(folders) }
    }

    suspend fun saveCustomDrawerFolders(folders: List<CustomDrawerFolder>) {
        context.launcherDataStore.edit { it[Keys.customDrawerFoldersJson] = json.encodeToString(folders) }
    }

    suspend fun saveWidgetPlacements(widgets: List<WidgetPlacement>) {
        context.launcherDataStore.edit { it[Keys.widgetPlacementsJson] = json.encodeToString(widgets) }
    }

    suspend fun saveQuickContacts(contacts: List<QuickContact>) {
        context.launcherDataStore.edit { it[Keys.quickContactsJson] = json.encodeToString(contacts) }
    }

    private inline fun <reified T> decodeList(raw: String?): List<T> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<T>>(raw) }.getOrDefault(emptyList())
    }

    private inline fun <reified E : Enum<E>> enumOrDefault(raw: String?, default: E): E {
        if (raw.isNullOrBlank()) return default
        return runCatching { enumValueOf<E>(raw) }.getOrDefault(default)
    }
}
