package com.pixelglass.launcher

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pixelglass.launcher.data.model.SwipeDownAction
import com.pixelglass.launcher.data.model.WidgetPlacement
import com.pixelglass.launcher.system.ContactPickerHelper
import com.pixelglass.launcher.system.DiscoveredWidgetInfo
import com.pixelglass.launcher.system.ScreenLockAccessibilityService
import com.pixelglass.launcher.system.SystemIntents
import com.pixelglass.launcher.ui.screens.LauncherRootScreen
import com.pixelglass.launcher.ui.theme.PixelGlassTheme
import com.pixelglass.launcher.ui.viewmodel.LauncherViewModel
import java.util.function.Consumer

class LauncherActivity : ComponentActivity() {
    private val viewModel: LauncherViewModel by viewModels()

    private var wasPaused = false
    private var isResumedState by mutableStateOf(false)
    private var crossWindowBlurEnabled by mutableStateOf(false)
    private var showAccessibilityPrompt by mutableStateOf(false)
    private var blurListener: Consumer<Boolean>? = null

    private var pendingWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    private var pendingWidgetInfo: DiscoveredWidgetInfo? = null
    private var pendingWidgetPage: Int = 0

    private val bindWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val id = pendingWidgetId
        val info = pendingWidgetInfo
        if (result.resultCode == RESULT_OK && id != AppWidgetManager.INVALID_APPWIDGET_ID && info != null) {
            finishOrConfigureWidget(id, info, pendingWidgetPage)
        } else if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
            runCatching { viewModel.widgetHost.deleteAppWidgetId(id) }
            clearPendingWidget()
        }
    }

    private val contactPickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val uri = result.data?.data
            if (uri != null) {
                val contacts = ContactPickerHelper.readSessionContacts(this, uri)
                viewModel.mergeQuickContacts(contacts)
                Toast.makeText(
                    this,
                    "Added ${contacts.size} contact${if (contacts.size == 1) "" else "s"} (no READ_CONTACTS needed)",
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    private val vaultUnlockLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            viewModel.setVaultOpen(true)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        window.isNavigationBarContrastEnforced = false

        val wm = getSystemService(WindowManager::class.java)
        if (wm != null) {
            crossWindowBlurEnabled = runCatching { wm.isCrossWindowBlurEnabled }.getOrDefault(false)
            val listener = Consumer<Boolean> { enabled -> crossWindowBlurEnabled = enabled }
            blurListener = listener
            runCatching { wm.addCrossWindowBlurEnabledListener(mainExecutor, listener) }
        }

        val animatorScale = runCatching {
            Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
        val animationsEnabled = animatorScale > 0f

        if (intent?.action == Intent.ACTION_APPLICATION_PREFERENCES) {
            viewModel.setSettingsOpen(true)
        }

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val allApps by viewModel.allApps.collectAsStateWithLifecycle()
            val dockOrderKeys by viewModel.dockOrderKeys.collectAsStateWithLifecycle()
            val homeFolders by viewModel.homeFolders.collectAsStateWithLifecycle()
            val customDrawerFolders by viewModel.customDrawerFolders.collectAsStateWithLifecycle()
            val widgetPlacements by viewModel.widgetPlacements.collectAsStateWithLifecycle()
            val quickContacts by viewModel.quickContacts.collectAsStateWithLifecycle()
            val iconPacks by viewModel.iconPacks.collectAsStateWithLifecycle()
            val memorySnapshot by viewModel.memorySnapshot.collectAsStateWithLifecycle()

            val isDrawerOpen by viewModel.isDrawerOpen.collectAsStateWithLifecycle()
            val isSearchOpen by viewModel.isSearchOpen.collectAsStateWithLifecycle()
            val isSettingsOpen by viewModel.isSettingsOpen.collectAsStateWithLifecycle()
            val isVaultOpen by viewModel.isVaultOpen.collectAsStateWithLifecycle()
            val homeReturnEpoch by viewModel.homeReturnEpoch.collectAsStateWithLifecycle()

            val density = LocalDensity.current
            val overlayOpen = isDrawerOpen || isSearchOpen || isSettingsOpen || isVaultOpen
            val targetBlurPx = with(density) {
                if (overlayOpen) settings.glassIntensity.blurRadiusDp.dp.roundToPx() else 0
            }

            // Native Android 17 hardware cross-window blur via SurfaceFlinger (zero wallpaper bitmap RAM)
            LaunchedEffect(crossWindowBlurEnabled, targetBlurPx) {
                runCatching {
                    window.setBackgroundBlurRadius(if (crossWindowBlurEnabled) targetBlurPx else 0)
                }
            }

            val visibleApps = remember(allApps, settings.hiddenPackages, settings.showLockedAppsInDrawer) {
                allApps.filter { app ->
                    val hidden = app.packageName in settings.hiddenPackages
                    val lockedHidden = (app.isSystemLocked || app.isPrivateProfile) && !settings.showLockedAppsInDrawer
                    !hidden && !lockedHidden
                }
            }

            val dockApps = remember(visibleApps, dockOrderKeys, settings.dockCapacity, settings.enableDockPagination) {
                val maxDock = if (settings.enableDockPagination) settings.dockCapacity * 2 else settings.dockCapacity
                if (dockOrderKeys.isEmpty()) {
                    visibleApps.take(maxDock)
                } else {
                    val map = visibleApps.associateBy { it.stableKey }
                    val ordered = dockOrderKeys.mapNotNull { map[it] }.toMutableList()
                    for (app in visibleApps) {
                        if (ordered.size >= maxDock) break
                        if (ordered.none { it.stableKey == app.stableKey }) ordered.add(app)
                    }
                    ordered.take(maxDock)
                }
            }

            val homeGridApps = remember(visibleApps, dockApps, homeFolders) {
                val dockSet = dockApps.mapTo(HashSet()) { it.stableKey }
                val folderAppSet = homeFolders.flatMapTo(HashSet()) { it.appKeys }
                visibleApps.filterNot { it.stableKey in dockSet || it.stableKey in folderAppSet }
            }

            PixelGlassTheme(
                darkTheme = isSystemInDarkTheme(),
                accentHueOverride = settings.accentHueOverride,
                glassIntensity = settings.glassIntensity,
                supportsCrossWindowBlur = crossWindowBlurEnabled,
                animationsEnabled = animationsEnabled && isResumedState,
            ) {
                LauncherRootScreen(
                    allApps = allApps,
                    homeGridApps = homeGridApps,
                    dockApps = dockApps,
                    homeFolders = homeFolders,
                    customDrawerFolders = customDrawerFolders,
                    widgetPlacements = widgetPlacements,
                    quickContacts = quickContacts,
                    iconPacks = iconPacks,
                    memorySnapshot = memorySnapshot,
                    settings = settings,
                    homeReturnEpoch = homeReturnEpoch,
                    animateShaders = animationsEnabled && isResumedState,
                    isDrawerOpen = isDrawerOpen,
                    isSearchOpen = isSearchOpen,
                    isSettingsOpen = isSettingsOpen,
                    isVaultOpen = isVaultOpen,
                    showAccessibilityPrompt = showAccessibilityPrompt,
                    widgetHost = viewModel.widgetHost,
                    iconCache = viewModel.iconCache,
                    loadDrawable = viewModel::loadDrawable,
                    getAppShortcuts = viewModel::getAppShortcuts,
                    onStartShortcut = viewModel::startShortcut,
                    onLaunchApp = viewModel::launchApp,
                    onOpenAppInfo = viewModel::openAppInfo,
                    onReorderDock = { from, to -> viewModel.reorderDock(from, to, dockApps) },
                    onCreateHomeFolder = viewModel::createHomeFolder,
                    onAddAppToHomeFolder = viewModel::addAppToHomeFolder,
                    onRemoveAppFromHomeFolder = viewModel::removeAppFromHomeFolder,
                    onRenameHomeFolder = viewModel::renameHomeFolder,
                    onDeleteHomeFolder = viewModel::deleteHomeFolder,
                    onCreateDrawerFolder = viewModel::createDrawerFolder,
                    onAddAppToDrawerFolder = viewModel::addAppToDrawerFolder,
                    onDeleteDrawerFolder = viewModel::deleteDrawerFolder,
                    onToggleHideApp = viewModel::toggleHideApp,
                    onSelectWidgetToAdd = ::beginAddWidget,
                    onResizeWidget = viewModel::resizeWidget,
                    onBringWidgetToFront = viewModel::bringWidgetToFront,
                    onRemoveWidget = viewModel::removeWidget,
                    onUpdateSettings = viewModel::updateSettings,
                    onPickContacts = {
                        runCatching { contactPickerLauncher.launch(ContactPickerHelper.buildPickerIntent()) }
                            .onFailure {
                                Toast.makeText(this, "No Contacts Picker available", Toast.LENGTH_SHORT).show()
                            }
                    },
                    onRemoveQuickContact = viewModel::removeQuickContact,
                    onClearQuickContacts = viewModel::clearQuickContacts,
                    onClearIconCache = viewModel::clearIconCache,
                    onRefreshDiagnostics = viewModel::refreshMemoryDiagnostics,
                    onOpenDrawer = { viewModel.setDrawerOpen(true) },
                    onCloseDrawer = { viewModel.setDrawerOpen(false) },
                    onOpenSearch = { viewModel.setSearchOpen(true) },
                    onCloseSearch = { viewModel.setSearchOpen(false) },
                    onOpenSettings = { viewModel.setSettingsOpen(true) },
                    onCloseSettings = { viewModel.setSettingsOpen(false) },
                    onRequestOpenVault = {
                        val unlockIntent = viewModel.createUnlockVaultIntent()
                        if (unlockIntent != null) {
                            runCatching { vaultUnlockLauncher.launch(unlockIntent) }
                                .onFailure { viewModel.setVaultOpen(true) }
                        } else {
                            viewModel.setVaultOpen(true)
                        }
                    },
                    onCloseVault = { viewModel.setVaultOpen(false) },
                    onSwipeDown = { isRight -> handleSwipeDown(settings.swipeDownAction, isRight) },
                    onDoubleTapEmpty = {
                        if (!ScreenLockAccessibilityService.lockScreen()) {
                            showAccessibilityPrompt = true
                        }
                    },
                    onDismissAccessibilityPrompt = { showAccessibilityPrompt = false },
                )
            }
        }
    }

    private fun handleSwipeDown(action: SwipeDownAction, isRightHalf: Boolean) {
        when (action) {
            SwipeDownAction.SPLIT_NOTIFICATIONS_QS -> {
                if (isRightHalf) {
                    if (!ScreenLockAccessibilityService.openQuickSettings()) {
                        SystemIntents.expandQuickSettingsFallback(this)
                    }
                } else {
                    if (!ScreenLockAccessibilityService.openNotifications()) {
                        SystemIntents.expandNotificationsFallback(this)
                    }
                }
            }
            SwipeDownAction.NOTIFICATIONS -> {
                if (!ScreenLockAccessibilityService.openNotifications()) {
                    SystemIntents.expandNotificationsFallback(this)
                }
            }
            SwipeDownAction.SEARCH -> viewModel.setSearchOpen(true)
            SwipeDownAction.NONE -> Unit
        }
    }

    private fun beginAddWidget(discovered: DiscoveredWidgetInfo, pageIndex: Int) {
        val manager = AppWidgetManager.getInstance(this) ?: return
        val id = runCatching { viewModel.widgetHost.allocateAppWidgetId() }.getOrElse { return }
        pendingWidgetId = id
        pendingWidgetInfo = discovered
        pendingWidgetPage = pageIndex

        val bound = runCatching { manager.bindAppWidgetIdIfAllowed(id, discovered.info.provider) }.getOrDefault(false)
        if (bound) {
            finishOrConfigureWidget(id, discovered, pageIndex)
        } else {
            val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, discovered.info.provider)
            }
            runCatching { bindWidgetLauncher.launch(bindIntent) }.onFailure {
                runCatching { viewModel.widgetHost.deleteAppWidgetId(id) }
                clearPendingWidget()
            }
        }
    }

    private fun finishOrConfigureWidget(id: Int, discovered: DiscoveredWidgetInfo, pageIndex: Int) {
        if (discovered.info.configure != null) {
            runCatching {
                viewModel.widgetHost.startAppWidgetConfigureActivityForResult(
                    this,
                    id,
                    0,
                    REQUEST_CONFIGURE_WIDGET,
                    null,
                )
            }.onFailure {
                commitWidget(id, discovered, pageIndex)
            }
        } else {
            commitWidget(id, discovered, pageIndex)
        }
    }

    @Deprecated("Required for AppWidgetHost.startAppWidgetConfigureActivityForResult")
    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CONFIGURE_WIDGET) {
            val id = pendingWidgetId
            val info = pendingWidgetInfo
            if (resultCode == RESULT_OK && id != AppWidgetManager.INVALID_APPWIDGET_ID && info != null) {
                commitWidget(id, info, pendingWidgetPage)
            } else if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
                runCatching { viewModel.widgetHost.deleteAppWidgetId(id) }
                clearPendingWidget()
            }
        }
    }

    private fun commitWidget(id: Int, discovered: DiscoveredWidgetInfo, pageIndex: Int) {
        viewModel.addWidgetPlacement(
            WidgetPlacement(
                appWidgetId = id,
                pageIndex = pageIndex,
                col = 0,
                row = 0,
                spanCols = discovered.spanCols,
                spanRows = discovered.spanRows,
            ),
        )
        clearPendingWidget()
    }

    private fun clearPendingWidget() {
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        pendingWidgetInfo = null
        pendingWidgetPage = 0
    }

    override fun onStart() {
        super.onStart()
        runCatching { viewModel.widgetHost.startListening() }
    }

    override fun onStop() {
        runCatching { viewModel.widgetHost.stopListening() }
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        isResumedState = true
        if (wasPaused) {
            wasPaused = false
            viewModel.triggerHomeReturnAnimation()
        }
    }

    override fun onPause() {
        super.onPause()
        isResumedState = false
        wasPaused = true
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        when {
            intent.action == Intent.ACTION_APPLICATION_PREFERENCES -> viewModel.setSettingsOpen(true)
            intent.hasCategory(Intent.CATEGORY_HOME) -> viewModel.triggerHomeReturnAnimation()
        }
    }

    override fun onDestroy() {
        val listener = blurListener
        if (listener != null) {
            val wm = getSystemService(WindowManager::class.java)
            runCatching { wm?.removeCrossWindowBlurEnabledListener(listener) }
        }
        super.onDestroy()
    }

    companion object {
        private const val REQUEST_CONFIGURE_WIDGET = 4102
    }
}
