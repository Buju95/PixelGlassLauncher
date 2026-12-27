package com.pixelglass.launcher.ui.viewmodel

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.graphics.drawable.Drawable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pixelglass.launcher.PixelGlassApplication
import com.pixelglass.launcher.data.cache.BoundedIconCache
import com.pixelglass.launcher.data.cache.MemorySnapshot
import com.pixelglass.launcher.data.model.AppEntry
import com.pixelglass.launcher.data.model.CustomDrawerFolder
import com.pixelglass.launcher.data.model.HomeFolder
import com.pixelglass.launcher.data.model.LauncherSettings
import com.pixelglass.launcher.data.model.QuickContact
import com.pixelglass.launcher.data.model.WidgetPlacement
import com.pixelglass.launcher.data.repository.IconPackInfo
import com.pixelglass.launcher.system.LauncherAppWidgetHost
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as PixelGlassApplication).container
    val iconCache: BoundedIconCache = container.iconCache
    val widgetHost: LauncherAppWidgetHost = container.widgetHost
    private val appsRepository = container.launcherAppsRepository
    private val prefs = container.preferencesRepository
    private val iconPackManager = container.iconPackManager
    private val memoryDiagnostics = container.memoryDiagnostics
    private val appLockProvider = container.appLockStatusProvider

    val allApps: StateFlow<List<AppEntry>> = appsRepository.apps

    val settings: StateFlow<LauncherSettings> = prefs.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, LauncherSettings())

    val dockOrderKeys: StateFlow<List<String>> = prefs.dockOrderFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val homeFolders: StateFlow<List<HomeFolder>> = prefs.homeFoldersFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val customDrawerFolders: StateFlow<List<CustomDrawerFolder>> = prefs.customDrawerFoldersFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val widgetPlacements: StateFlow<List<WidgetPlacement>> = prefs.widgetPlacementsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val quickContacts: StateFlow<List<QuickContact>> = prefs.quickContactsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _iconPacks = MutableStateFlow<List<IconPackInfo>>(emptyList())
    val iconPacks: StateFlow<List<IconPackInfo>> = _iconPacks.asStateFlow()

    private val _memorySnapshot = MutableStateFlow(memoryDiagnostics.snapshot())
    val memorySnapshot: StateFlow<MemorySnapshot> = _memorySnapshot.asStateFlow()

    private val _isDrawerOpen = MutableStateFlow(false)
    val isDrawerOpen: StateFlow<Boolean> = _isDrawerOpen.asStateFlow()

    private val _isSearchOpen = MutableStateFlow(false)
    val isSearchOpen: StateFlow<Boolean> = _isSearchOpen.asStateFlow()

    private val _isSettingsOpen = MutableStateFlow(false)
    val isSettingsOpen: StateFlow<Boolean> = _isSettingsOpen.asStateFlow()

    private val _isVaultOpen = MutableStateFlow(false)
    val isVaultOpen: StateFlow<Boolean> = _isVaultOpen.asStateFlow()

    private val _homeReturnEpoch = MutableStateFlow(0)
    val homeReturnEpoch: StateFlow<Int> = _homeReturnEpoch.asStateFlow()

    init {
        refreshIconPacks()
    }

    fun setDrawerOpen(open: Boolean) {
        _isDrawerOpen.value = open
    }

    fun setSearchOpen(open: Boolean) {
        _isSearchOpen.value = open
    }

    fun setSettingsOpen(open: Boolean) {
        _isSettingsOpen.value = open
        if (open) {
            refreshIconPacks()
            refreshMemoryDiagnostics()
        }
    }

    fun setVaultOpen(open: Boolean) {
        _isVaultOpen.value = open
    }

    fun triggerHomeReturnAnimation() {
        _isDrawerOpen.value = false
        _isSearchOpen.value = false
        _isSettingsOpen.value = false
        _isVaultOpen.value = false
        _homeReturnEpoch.update { it + 1 }
    }

    fun updateSettings(transform: (LauncherSettings) -> LauncherSettings) {
        val current = settings.value
        val updated = transform(current)
        if (updated.iconPackPackage != current.iconPackPackage) {
            iconCache.clear()
        }
        viewModelScope.launch {
            prefs.saveSettings(updated)
        }
    }

    fun reorderDock(fromIndex: Int, toIndex: Int, currentDock: List<AppEntry>) {
        if (fromIndex == toIndex || fromIndex !in currentDock.indices || toIndex !in currentDock.indices) return
        val mutable = currentDock.map { it.stableKey }.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        viewModelScope.launch { prefs.saveDockOrder(mutable) }
    }

    fun createHomeFolder(title: String, initialApp: AppEntry) {
        val updated = homeFolders.value + HomeFolder(
            id = UUID.randomUUID().toString(),
            title = title.ifBlank { "Folder" },
            appKeys = listOf(initialApp.stableKey),
        )
        viewModelScope.launch { prefs.saveHomeFolders(updated) }
    }

    fun addAppToHomeFolder(folderId: String, app: AppEntry) {
        val updated = homeFolders.value.map { folder ->
            if (folder.id == folderId && app.stableKey !in folder.appKeys) {
                folder.copy(appKeys = folder.appKeys + app.stableKey)
            } else folder
        }
        viewModelScope.launch { prefs.saveHomeFolders(updated) }
    }

    fun removeAppFromHomeFolder(folderId: String, app: AppEntry) {
        val updated = homeFolders.value.map { folder ->
            if (folder.id == folderId) folder.copy(appKeys = folder.appKeys - app.stableKey) else folder
        }
        viewModelScope.launch { prefs.saveHomeFolders(updated) }
    }

    fun renameHomeFolder(folderId: String, newTitle: String) {
        val updated = homeFolders.value.map { folder ->
            if (folder.id == folderId) folder.copy(title = newTitle) else folder
        }
        viewModelScope.launch { prefs.saveHomeFolders(updated) }
    }

    fun deleteHomeFolder(folderId: String) {
        val updated = homeFolders.value.filterNot { it.id == folderId }
        viewModelScope.launch { prefs.saveHomeFolders(updated) }
    }

    fun createDrawerFolder(title: String) {
        val updated = customDrawerFolders.value + CustomDrawerFolder(
            id = UUID.randomUUID().toString(),
            title = title,
            appKeys = emptyList(),
        )
        viewModelScope.launch { prefs.saveCustomDrawerFolders(updated) }
    }

    fun addAppToDrawerFolder(folderId: String, app: AppEntry) {
        val updated = customDrawerFolders.value.map { folder ->
            if (folder.id == folderId && app.stableKey !in folder.appKeys) {
                folder.copy(appKeys = folder.appKeys + app.stableKey)
            } else folder
        }
        viewModelScope.launch { prefs.saveCustomDrawerFolders(updated) }
    }

    fun deleteDrawerFolder(folderId: String) {
        val updated = customDrawerFolders.value.filterNot { it.id == folderId }
        viewModelScope.launch { prefs.saveCustomDrawerFolders(updated) }
    }

    fun toggleHideApp(packageName: String) {
        updateSettings { current ->
            val next = if (packageName in current.hiddenPackages) {
                current.hiddenPackages - packageName
            } else {
                current.hiddenPackages + packageName
            }
            current.copy(hiddenPackages = next)
        }
    }

    fun addWidgetPlacement(placement: WidgetPlacement) {
        val current = widgetPlacements.value
        val maxZ = current.maxOfOrNull { it.zOrder } ?: 0
        val next = current + placement.copy(zOrder = maxZ + 1)
            .clampedToGrid(settings.value.homeColumns, settings.value.homeRows)
        viewModelScope.launch { prefs.saveWidgetPlacements(next) }
    }

    fun resizeWidget(appWidgetId: Int, deltaCols: Int, deltaRows: Int) {
        val cols = settings.value.homeColumns
        val rows = settings.value.homeRows
        val next = widgetPlacements.value.map { w ->
            if (w.appWidgetId == appWidgetId) {
                w.copy(
                    spanCols = (w.spanCols + deltaCols).coerceIn(1, cols),
                    spanRows = (w.spanRows + deltaRows).coerceIn(1, 5),
                ).clampedToGrid(cols, rows)
            } else w
        }
        viewModelScope.launch { prefs.saveWidgetPlacements(next) }
    }

    fun bringWidgetToFront(appWidgetId: Int) {
        val current = widgetPlacements.value
        val maxZ = current.maxOfOrNull { it.zOrder } ?: 0
        val next = current.map { w ->
            if (w.appWidgetId == appWidgetId) w.copy(zOrder = maxZ + 1) else w
        }
        viewModelScope.launch { prefs.saveWidgetPlacements(next) }
    }

    fun removeWidget(appWidgetId: Int) {
        runCatching { widgetHost.deleteAppWidgetId(appWidgetId) }
        val next = widgetPlacements.value.filterNot { it.appWidgetId == appWidgetId }
        viewModelScope.launch { prefs.saveWidgetPlacements(next) }
    }

    fun mergeQuickContacts(newContacts: List<QuickContact>) {
        if (newContacts.isEmpty()) return
        val byKey = LinkedHashMap<String, QuickContact>()
        for (existing in quickContacts.value) byKey[existing.lookupKey] = existing
        for (incoming in newContacts) byKey[incoming.lookupKey] = incoming
        viewModelScope.launch { prefs.saveQuickContacts(byKey.values.toList()) }
    }

    fun removeQuickContact(lookupKey: String) {
        val next = quickContacts.value.filterNot { it.lookupKey == lookupKey }
        viewModelScope.launch { prefs.saveQuickContacts(next) }
    }

    fun clearQuickContacts() {
        viewModelScope.launch { prefs.saveQuickContacts(emptyList()) }
    }

    fun refreshIconPacks() {
        viewModelScope.launch(Dispatchers.IO) {
            _iconPacks.value = iconPackManager.discoverIconPacks()
        }
    }

    fun clearIconCache() {
        iconCache.clear()
        iconPackManager.clearCache()
    }

    fun refreshMemoryDiagnostics() {
        viewModelScope.launch(Dispatchers.IO) {
            _memorySnapshot.value = memoryDiagnostics.snapshot()
        }
    }

    fun createUnlockVaultIntent(): Intent? = appLockProvider.createUnlockVaultIntent()

    fun getAppShortcuts(entry: AppEntry): List<ShortcutInfo> = appsRepository.getAppShortcuts(entry)

    fun startShortcut(shortcut: ShortcutInfo): Boolean = appsRepository.startShortcut(shortcut)

    suspend fun loadDrawable(
        entry: AppEntry,
        densityDpi: Int,
        iconPackPackage: String?,
    ): Drawable? {
        if (!iconPackPackage.isNullOrBlank()) {
            val packed = iconPackManager.loadPackDrawable(
                packPackage = iconPackPackage,
                targetComponent = ComponentName(entry.packageName, entry.activityName),
            )
            if (packed != null) return packed
        }
        return appsRepository.loadSystemDrawable(entry, densityDpi)
    }

    fun launchApp(entry: AppEntry): Boolean = appsRepository.launchApp(entry)
    fun openAppInfo(entry: AppEntry): Boolean = appsRepository.openAppInfo(entry)
}
