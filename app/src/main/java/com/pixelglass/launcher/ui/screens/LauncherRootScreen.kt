package com.pixelglass.launcher.ui.screens

import android.content.pm.ShortcutInfo
import android.graphics.drawable.Drawable
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.pixelglass.launcher.data.cache.BoundedIconCache
import com.pixelglass.launcher.data.cache.MemorySnapshot
import com.pixelglass.launcher.data.model.AppEntry
import com.pixelglass.launcher.data.model.CustomDrawerFolder
import com.pixelglass.launcher.data.model.HomeFolder
import com.pixelglass.launcher.data.model.LauncherSettings
import com.pixelglass.launcher.data.model.LeftPageMode
import com.pixelglass.launcher.data.model.QuickContact
import com.pixelglass.launcher.data.model.SearchBehavior
import com.pixelglass.launcher.data.model.SwipeDownAction
import com.pixelglass.launcher.data.model.WidgetPlacement
import com.pixelglass.launcher.data.repository.IconPackInfo
import com.pixelglass.launcher.system.DiscoveredWidgetInfo
import com.pixelglass.launcher.system.LauncherAppWidgetHost
import com.pixelglass.launcher.system.SystemIntents
import com.pixelglass.launcher.ui.components.AppIconTile
import com.pixelglass.launcher.ui.components.AtAGlanceHeader
import com.pixelglass.launcher.ui.components.ExpandedFolderOverlay
import com.pixelglass.launcher.ui.components.FloatingPillDock
import com.pixelglass.launcher.ui.components.GeminiSearchPill
import com.pixelglass.launcher.ui.components.HomeFolderTile
import com.pixelglass.launcher.ui.components.WidgetHostCard
import com.pixelglass.launcher.ui.components.WidgetPickerSheet
import com.pixelglass.launcher.ui.theme.liquidGlass
import com.pixelglass.launcher.ui.theme.workspaceBackdropBlur
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Complete Phase 3 LauncherRootScreen uniting:
 * - Return-to-home M3E spring fade/scale animation fallback
 * - Optional Left-Most page (Disabled, Custom Widget Page, or Discover Shortcut)
 * - Removable At a Glance header, free-stacking resizable widgets, Cover Folders, Home Grid
 * - Floating Liquid Glass Pill Dock + Gemini-inspired iridescent Search Pill
 * - Categorized / Custom-Folder App Drawer with Hidden & Locked Vault
 * - Universal Search with Android 17 Session Contacts Picker
 * - Widget Picker, Settings Screen, Context Menus, and Accessibility Fallback dialog
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LauncherRootScreen(
    allApps: List<AppEntry>,
    homeGridApps: List<AppEntry>,
    dockApps: List<AppEntry>,
    homeFolders: List<HomeFolder>,
    customDrawerFolders: List<CustomDrawerFolder>,
    widgetPlacements: List<WidgetPlacement>,
    quickContacts: List<QuickContact>,
    iconPacks: List<IconPackInfo>,
    memorySnapshot: MemorySnapshot,
    settings: LauncherSettings,
    homeReturnEpoch: Int,
    animateShaders: Boolean,
    isDrawerOpen: Boolean,
    isSearchOpen: Boolean,
    isSettingsOpen: Boolean,
    isVaultOpen: Boolean,
    showAccessibilityPrompt: Boolean,
    widgetHost: LauncherAppWidgetHost,
    iconCache: BoundedIconCache,
    loadDrawable: suspend (AppEntry, Int, String?) -> Drawable?,
    getAppShortcuts: (AppEntry) -> List<ShortcutInfo>,
    onStartShortcut: (ShortcutInfo) -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onOpenAppInfo: (AppEntry) -> Unit,
    onReorderDock: (Int, Int) -> Unit,
    onCreateHomeFolder: (String, AppEntry) -> Unit,
    onAddAppToHomeFolder: (String, AppEntry) -> Unit,
    onRemoveAppFromHomeFolder: (String, AppEntry) -> Unit,
    onRenameHomeFolder: (String, String) -> Unit,
    onDeleteHomeFolder: (String) -> Unit,
    onCreateDrawerFolder: (String) -> Unit,
    onAddAppToDrawerFolder: (String, AppEntry) -> Unit,
    onDeleteDrawerFolder: (String) -> Unit,
    onToggleHideApp: (String) -> Unit,
    onSelectWidgetToAdd: (DiscoveredWidgetInfo, pageIndex: Int) -> Unit,
    onResizeWidget: (Int, Int, Int) -> Unit,
    onBringWidgetToFront: (Int) -> Unit,
    onRemoveWidget: (Int) -> Unit,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onPickContacts: () -> Unit,
    onRemoveQuickContact: (String) -> Unit,
    onClearQuickContacts: () -> Unit,
    onClearIconCache: () -> Unit,
    onRefreshDiagnostics: () -> Unit,
    onOpenDrawer: () -> Unit,
    onCloseDrawer: () -> Unit,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onCloseSettings: () -> Unit,
    onRequestOpenVault: () -> Unit,
    onCloseVault: () -> Unit,
    onSwipeDown: (isRightHalf: Boolean) -> Unit,
    onDoubleTapEmpty: () -> Unit,
    onDismissAccessibilityPrompt: () -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    var contextMenuApp by remember { mutableStateOf<AppEntry?>(null) }
    var showWorkspaceMenu by remember { mutableStateOf(false) }
    var widgetPickerPage by remember { mutableStateOf<Int?>(null) }
    var expandedFolderId by remember { mutableStateOf<String?>(null) }
    var folderAddAppsId by remember { mutableStateOf<String?>(null) }
    var editingWidgetId by remember { mutableStateOf<Int?>(null) }
    var createFolderForApp by remember { mutableStateOf<AppEntry?>(null) }

    val hasLeftPage = settings.leftPageMode != LeftPageMode.DISABLED
    val pageCount = if (hasLeftPage) 2 else 1
    val initialWorkspacePage = if (hasLeftPage) 1 else 0
    val workspacePager = rememberPagerState(initialPage = initialWorkspacePage, pageCount = { pageCount })

    // Keep landing page aligned when leftPageMode toggles
    LaunchedEffect(hasLeftPage) {
        val target = if (hasLeftPage) 1 else 0
        if (workspacePager.currentPage >= pageCount) {
            workspacePager.scrollToPage(target)
        }
    }

    // Third-party gesture navigation fallback: M3E spring fade/scale on return home
    val returnScale = remember { Animatable(1f) }
    val returnAlpha = remember { Animatable(1f) }
    val dockSlideY = remember { Animatable(0f) }

    LaunchedEffect(homeReturnEpoch) {
        if (homeReturnEpoch > 0) {
            contextMenuApp = null
            showWorkspaceMenu = false
            widgetPickerPage = null
            expandedFolderId = null
            editingWidgetId = null
            returnScale.snapTo(0.93f)
            returnAlpha.snapTo(0.05f)
            dockSlideY.snapTo(with(density) { 26.dp.toPx() })
            coroutineScope {
                launch {
                    returnScale.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 420f))
                }
                launch {
                    returnAlpha.animateTo(1f, tween(durationMillis = 190))
                }
                launch {
                    dockSlideY.animateTo(0f, spring(dampingRatio = 0.76f, stiffness = 440f))
                }
            }
        }
    }

    val overlayVisible = isDrawerOpen || isSearchOpen || isSettingsOpen || isVaultOpen ||
        expandedFolderId != null || widgetPickerPage != null || contextMenuApp != null || showWorkspaceMenu
    val backdropBlur by animateDpAsState(
        targetValue = if (overlayVisible) settings.glassIntensity.blurRadiusDp.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 360f),
        label = "workspaceBlur",
    )

    val statusBarTopPx = WindowInsets.statusBars.getTop(density).toFloat()
    val navBarBottomPx = WindowInsets.navigationBars.getBottom(density).toFloat()
    val edgeGuardPx = with(density) { 24.dp.toPx() }
    val swipeThresholdPx = with(density) { 46.dp.toPx() }

    val appsByKey = remember(allApps) { allApps.associateBy { it.stableKey } }
    val expandedFolder = expandedFolderId?.let { id -> homeFolders.firstOrNull { it.id == id } }

    BackHandler(enabled = overlayVisible || editingWidgetId != null) {
        when {
            contextMenuApp != null -> contextMenuApp = null
            showWorkspaceMenu -> showWorkspaceMenu = false
            folderAddAppsId != null -> folderAddAppsId = null
            expandedFolderId != null -> expandedFolderId = null
            widgetPickerPage != null -> widgetPickerPage = null
            isVaultOpen -> onCloseVault()
            isSettingsOpen -> onCloseSettings()
            isSearchOpen -> onCloseSearch()
            isDrawerOpen -> onCloseDrawer()
            editingWidgetId != null -> editingWidgetId = null
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Home workspace layer with spring return animation and real-time backdrop blur
        Column(
            modifier = Modifier
                .fillMaxSize()
                .workspaceBackdropBlur(backdropBlur)
                .graphicsLayer {
                    scaleX = returnScale.value
                    scaleY = returnScale.value
                    alpha = returnAlpha.value
                }
                .pointerInput(settings.swipeUpForDrawer, settings.swipeDownAction, statusBarTopPx, navBarBottomPx) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val startPos = down.position
                        val h = size.height.toFloat()
                        val w = size.width.toFloat()
                        // Respect Android 17 status bar, gesture bar, and side back-gesture zones.
                        val inSystemRegion = startPos.y < statusBarTopPx + edgeGuardPx ||
                            startPos.y > h - navBarBottomPx - edgeGuardPx ||
                            startPos.x < edgeGuardPx ||
                            startPos.x > w - edgeGuardPx
                        if (inSystemRegion) return@awaitEachGesture

                        var totalDy = 0f
                        var totalDx = 0f
                        var triggered = false
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            val delta = change.position - change.previousPosition
                            totalDx += delta.x
                            totalDy += delta.y
                            if (!triggered && abs(totalDy) > swipeThresholdPx && abs(totalDy) > abs(totalDx) * 1.25f) {
                                if (totalDy < 0 && settings.swipeUpForDrawer) {
                                    triggered = true
                                    onOpenDrawer()
                                } else if (totalDy > 0 && settings.swipeDownAction != SwipeDownAction.NONE) {
                                    triggered = true
                                    onSwipeDown(SystemIntents.isRightShadeRegion(startPos.x, w))
                                }
                            }
                        }
                    }
                }
                .combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { editingWidgetId = null },
                    onDoubleClick = { if (settings.doubleTapToLock) onDoubleTapEmpty() },
                    onLongClick = { showWorkspaceMenu = true },
                )
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 10.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            HorizontalPager(
                state = workspacePager,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) { pageIdx ->
                val isLeftPage = hasLeftPage && pageIdx == 0
                if (isLeftPage) {
                    LeftWorkspacePage(
                        mode = settings.leftPageMode,
                        widgets = widgetPlacements.filter { it.pageIndex == -1 }.sortedBy { it.zOrder },
                        settings = settings,
                        widgetHost = widgetHost,
                        editingWidgetId = editingWidgetId,
                        onEnterWidgetEdit = { editingWidgetId = it },
                        onExitWidgetEdit = { editingWidgetId = null },
                        onResizeWidget = onResizeWidget,
                        onBringWidgetToFront = onBringWidgetToFront,
                        onRemoveWidget = onRemoveWidget,
                        onAddWidgetClick = { widgetPickerPage = -1 },
                        onOpenDiscover = { SystemIntents.openDiscoverFeed(context) },
                    )
                } else {
                    MainHomeWorkspacePage(
                        settings = settings,
                        homeGridApps = homeGridApps,
                        homeFolders = homeFolders,
                        appsByKey = appsByKey,
                        widgets = widgetPlacements.filter { it.pageIndex == 0 }.sortedBy { it.zOrder },
                        widgetHost = widgetHost,
                        editingWidgetId = editingWidgetId,
                        iconCache = iconCache,
                        loadDrawable = loadDrawable,
                        onLaunchApp = onLaunchApp,
                        onLongPressApp = { contextMenuApp = it },
                        onExpandFolder = { expandedFolderId = it },
                        onEnterWidgetEdit = { editingWidgetId = it },
                        onExitWidgetEdit = { editingWidgetId = null },
                        onResizeWidget = onResizeWidget,
                        onBringWidgetToFront = onBringWidgetToFront,
                        onRemoveWidget = onRemoveWidget,
                    )
                }
            }

            // Bottom floating Liquid Glass pill dock + Gemini search pill
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { translationY = dockSlideY.value },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                FloatingPillDock(
                    dockApps = dockApps,
                    dockCapacity = settings.dockCapacity,
                    enablePagination = settings.enableDockPagination,
                    showLabels = settings.showDockLabels,
                    iconScale = settings.iconScale,
                    iconPackPackage = settings.iconPackPackage,
                    forceMonochromeIcons = settings.forceMonochromeIcons,
                    iconCache = iconCache,
                    loadDrawable = loadDrawable,
                    onLaunchApp = onLaunchApp,
                    onLongPressApp = { contextMenuApp = it },
                    onReorderDock = onReorderDock,
                )
                Spacer(Modifier.height(14.dp))
                GeminiSearchPill(
                    searchBehavior = settings.searchBehavior,
                    animateBorder = animateShaders && !overlayVisible,
                    isFocused = isSearchOpen,
                    onBarClick = {
                        when (settings.searchBehavior) {
                            SearchBehavior.UNIVERSAL_LOCAL -> onOpenSearch()
                            SearchBehavior.GOOGLE_APP -> {
                                if (!SystemIntents.openGoogleApp(context)) onOpenSearch()
                            }
                            SearchBehavior.GEMINI_OVERLAY -> {
                                if (!SystemIntents.openGemini(context)) onOpenSearch()
                            }
                        }
                    },
                    onVoiceClick = { SystemIntents.openVoiceSearch(context) },
                    onLensClick = { SystemIntents.openGoogleLens(context) },
                    onGeminiClick = { SystemIntents.openGemini(context) },
                )
            }
        }

        // Frosted App Drawer
        AnimatedVisibility(
            visible = isDrawerOpen,
            enter = slideInVertically(
                initialOffsetY = { it / 3 },
                animationSpec = spring(dampingRatio = 0.84f, stiffness = 360f),
            ) + fadeIn(tween(180)),
            exit = slideOutVertically(
                targetOffsetY = { it / 3 },
                animationSpec = spring(dampingRatio = 0.9f, stiffness = 420f),
            ) + fadeOut(tween(150)),
        ) {
            AppDrawerSheet(
                allApps = allApps,
                customFolders = customDrawerFolders,
                settings = settings,
                iconCache = iconCache,
                loadDrawable = loadDrawable,
                onLaunchApp = onLaunchApp,
                onLongPressApp = { contextMenuApp = it },
                onCreateDrawerFolder = onCreateDrawerFolder,
                onDeleteDrawerFolder = onDeleteDrawerFolder,
                onOpenVault = onRequestOpenVault,
                onPickContacts = onPickContacts,
                onOpenSettings = {
                    onCloseDrawer()
                    onOpenSettings()
                },
                onClose = onCloseDrawer,
            )
        }

        // Universal Search Overlay
        AnimatedVisibility(
            visible = isSearchOpen,
            enter = fadeIn(tween(160)) + slideInVertically(initialOffsetY = { it / 8 }),
            exit = fadeOut(tween(130)) + slideOutVertically(targetOffsetY = { it / 8 }),
        ) {
            val searchableApps = remember(allApps, settings.hiddenPackages) {
                allApps.filterNot { it.packageName in settings.hiddenPackages }
            }
            UniversalSearchOverlay(
                apps = searchableApps,
                quickContacts = quickContacts,
                iconCache = iconCache,
                iconPackPackage = settings.iconPackPackage,
                forceMonochromeIcons = settings.forceMonochromeIcons,
                loadDrawable = loadDrawable,
                onLaunchApp = onLaunchApp,
                onPickContactsClick = onPickContacts,
                onDismiss = onCloseSearch,
            )
        }

        // Expanded Folder Overlay
        AnimatedVisibility(
            visible = expandedFolder != null,
            enter = fadeIn(tween(160)),
            exit = fadeOut(tween(130)),
        ) {
            if (expandedFolder != null) {
                val folderApps = expandedFolder.appKeys.mapNotNull { appsByKey[it] }
                ExpandedFolderOverlay(
                    folder = expandedFolder,
                    folderApps = folderApps,
                    folderGridSize = settings.folderGridSize,
                    iconScale = settings.iconScale,
                    iconPackPackage = settings.iconPackPackage,
                    forceMonochromeIcons = settings.forceMonochromeIcons,
                    iconCache = iconCache,
                    loadDrawable = loadDrawable,
                    onRenameFolder = { onRenameHomeFolder(expandedFolder.id, it) },
                    onLaunchApp = onLaunchApp,
                    onRemoveAppFromFolder = { onRemoveAppFromHomeFolder(expandedFolder.id, it) },
                    onAddAppsClick = { folderAddAppsId = expandedFolder.id },
                    onDeleteFolder = {
                        onDeleteHomeFolder(expandedFolder.id)
                        expandedFolderId = null
                    },
                    onDismiss = { expandedFolderId = null },
                )
            }
        }

        // Hidden & Locked Apps Vault
        AnimatedVisibility(
            visible = isVaultOpen,
            enter = fadeIn(tween(160)),
            exit = fadeOut(tween(130)),
        ) {
            HiddenVaultSheet(
                apps = allApps.filter {
                    it.packageName in settings.hiddenPackages || it.isSystemLocked || it.isPrivateProfile
                },
                hiddenPackages = settings.hiddenPackages,
                iconCache = iconCache,
                loadDrawable = loadDrawable,
                onLaunchApp = onLaunchApp,
                onUnhide = onToggleHideApp,
                onDismiss = onCloseVault,
            )
        }

        // Widget Picker
        AnimatedVisibility(
            visible = widgetPickerPage != null,
            enter = fadeIn(tween(160)) + slideInVertically(initialOffsetY = { it / 6 }),
            exit = fadeOut(tween(130)) + slideOutVertically(targetOffsetY = { it / 6 }),
        ) {
            val page = widgetPickerPage
            if (page != null) {
                WidgetPickerSheet(
                    widgetHost = widgetHost,
                    homeColumns = settings.homeColumns,
                    targetPageIndex = page,
                    onSelectWidget = { info ->
                        onSelectWidgetToAdd(info, page)
                        widgetPickerPage = null
                    },
                    onDismiss = { widgetPickerPage = null },
                )
            }
        }

        // Full Settings Screen
        AnimatedVisibility(
            visible = isSettingsOpen,
            enter = fadeIn(tween(170)) + slideInVertically(initialOffsetY = { it / 10 }),
            exit = fadeOut(tween(140)) + slideOutVertically(targetOffsetY = { it / 10 }),
        ) {
            SettingsScreen(
                settings = settings,
                allApps = allApps,
                iconPacks = iconPacks,
                quickContacts = quickContacts,
                memorySnapshot = memorySnapshot,
                onUpdateSettings = onUpdateSettings,
                onPickContacts = onPickContacts,
                onRemoveQuickContact = onRemoveQuickContact,
                onClearQuickContacts = onClearQuickContacts,
                onClearIconCache = onClearIconCache,
                onRefreshDiagnostics = onRefreshDiagnostics,
                onDismiss = onCloseSettings,
            )
        }
    }

    // Icon Long-Press Context Menu
    val menuApp = contextMenuApp
    if (menuApp != null) {
        val shortcuts = remember(menuApp.stableKey) { getAppShortcuts(menuApp) }
        val isHidden = menuApp.packageName in settings.hiddenPackages
        AlertDialog(
            onDismissRequest = { contextMenuApp = null },
            title = { Text(menuApp.label) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    shortcuts.take(4).forEach { sc ->
                        val label = sc.shortLabel?.toString() ?: sc.longLabel?.toString() ?: "Shortcut"
                        ContextMenuItem(Icons.Rounded.Add, label) {
                            onStartShortcut(sc)
                            contextMenuApp = null
                        }
                    }
                    ContextMenuItem(Icons.Rounded.CreateNewFolder, "Create Home Folder") {
                        createFolderForApp = menuApp
                        contextMenuApp = null
                    }
                    homeFolders.take(3).forEach { folder ->
                        ContextMenuItem(Icons.Rounded.Folder, "Add to Home: ${folder.title}") {
                            onAddAppToHomeFolder(folder.id, menuApp)
                            contextMenuApp = null
                        }
                    }
                    customDrawerFolders.take(3).forEach { folder ->
                        ContextMenuItem(Icons.Rounded.Folder, "Add to Drawer: ${folder.title}") {
                            onAddAppToDrawerFolder(folder.id, menuApp)
                            contextMenuApp = null
                        }
                    }
                    ContextMenuItem(Icons.Rounded.VisibilityOff, if (isHidden) "Unhide App" else "Hide App") {
                        onToggleHideApp(menuApp.packageName)
                        contextMenuApp = null
                    }
                    ContextMenuItem(Icons.Rounded.Info, "App Info") {
                        onOpenAppInfo(menuApp)
                        contextMenuApp = null
                    }
                    ContextMenuItem(Icons.Rounded.Delete, "Uninstall", tint = MaterialTheme.colorScheme.error) {
                        SystemIntents.openUninstallDialog(context, menuApp.packageName)
                        contextMenuApp = null
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { contextMenuApp = null }) { Text("Close") }
            },
        )
    }

    // Create Folder dialog
    val newFolderSeed = createFolderForApp
    if (newFolderSeed != null) {
        var title by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { createFolderForApp = null },
            title = { Text("Create Home Folder") },
            text = {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Folder name") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCreateHomeFolder(title.trim().ifBlank { "Folder" }, newFolderSeed)
                        createFolderForApp = null
                    },
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { createFolderForApp = null }) { Text("Cancel") }
            },
        )
    }

    // Add apps to expanded folder dialog
    val targetFolderId = folderAddAppsId
    if (targetFolderId != null) {
        val folder = homeFolders.firstOrNull { it.id == targetFolderId }
        val candidates = allApps.filter { app -> folder?.appKeys?.contains(app.stableKey) != true }
        AlertDialog(
            onDismissRequest = { folderAddAppsId = null },
            title = { Text("Add to ${folder?.title ?: "Folder"}") },
            text = {
                LazyColumn(modifier = Modifier.height(300.dp)) {
                    items(candidates, key = { it.stableKey }) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onAddAppToHomeFolder(targetFolderId, app) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(app.label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { folderAddAppsId = null }) { Text("Done") }
            },
        )
    }

    // Workspace Long-Press Menu
    if (showWorkspaceMenu) {
        val activePageIndex = if (hasLeftPage && workspacePager.currentPage == 0) -1 else 0
        AlertDialog(
            onDismissRequest = { showWorkspaceMenu = false },
            title = { Text("Home Screen") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    ContextMenuItem(Icons.Rounded.Widgets, "Add Widget") {
                        showWorkspaceMenu = false
                        widgetPickerPage = activePageIndex
                    }
                    ContextMenuItem(Icons.Rounded.Settings, "Pixel Glass Settings") {
                        showWorkspaceMenu = false
                        onOpenSettings()
                    }
                    ContextMenuItem(Icons.Rounded.Home, "Default Home App") {
                        showWorkspaceMenu = false
                        SystemIntents.openHomeSettings(context)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showWorkspaceMenu = false }) { Text("Close") }
            },
        )
    }

    // Accessibility prompt for double-tap screen lock
    if (showAccessibilityPrompt) {
        AlertDialog(
            onDismissRequest = onDismissAccessibilityPrompt,
            title = { Text("Enable Double-Tap to Lock") },
            text = {
                Text(
                    "Android requires an optional Accessibility Service to lock the screen without rooting. " +
                        "Pixel Glass Screen Lock does not read any screen content or keystrokes.",
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDismissAccessibilityPrompt()
                        SystemIntents.openAccessibilitySettings(context)
                    },
                ) { Text("Open Settings") }
            },
            dismissButton = {
                TextButton(onClick = onDismissAccessibilityPrompt) { Text("Not Now") }
            },
        )
    }
}

@Composable
private fun MainHomeWorkspacePage(
    settings: LauncherSettings,
    homeGridApps: List<AppEntry>,
    homeFolders: List<HomeFolder>,
    appsByKey: Map<String, AppEntry>,
    widgets: List<WidgetPlacement>,
    widgetHost: LauncherAppWidgetHost,
    editingWidgetId: Int?,
    iconCache: BoundedIconCache,
    loadDrawable: suspend (AppEntry, Int, String?) -> Drawable?,
    onLaunchApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onExpandFolder: (String) -> Unit,
    onEnterWidgetEdit: (Int) -> Unit,
    onExitWidgetEdit: () -> Unit,
    onResizeWidget: (Int, Int, Int) -> Unit,
    onBringWidgetToFront: (Int) -> Unit,
    onRemoveWidget: (Int) -> Unit,
) {
    val safeCols = settings.homeColumns.coerceIn(4, 6)
    val safeRows = settings.homeRows.coerceIn(5, 7)

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        if (settings.showAtAGlance) {
            AtAGlanceHeader()
        } else {
            Spacer(Modifier.height(14.dp))
        }

        // Free-stacking widget area with reduced outer edge padding
        if (widgets.isNotEmpty()) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.55f)
                    .padding(horizontal = if (settings.reducedWidgetPadding) 4.dp else 14.dp),
            ) {
                val cellWidth = maxWidth / safeCols
                val cellHeight = (maxHeight / safeRows.coerceAtLeast(3)).coerceAtLeast(62.dp)
                widgets.forEach { placement ->
                    val clamped = placement.clampedToGrid(safeCols, safeRows)
                    val wDp = cellWidth * clamped.spanCols
                    val hDp = cellHeight * clamped.spanRows
                    WidgetHostCard(
                        placement = clamped,
                        widgetHost = widgetHost,
                        reducedPadding = settings.reducedWidgetPadding,
                        isEditing = editingWidgetId == clamped.appWidgetId,
                        widthDp = wDp,
                        heightDp = hDp,
                        onEnterEdit = { onEnterWidgetEdit(clamped.appWidgetId) },
                        onExitEdit = onExitWidgetEdit,
                        onResize = { dc, dr -> onResizeWidget(clamped.appWidgetId, dc, dr) },
                        onBringToFront = { onBringWidgetToFront(clamped.appWidgetId) },
                        onRemove = { onRemoveWidget(clamped.appWidgetId) },
                        modifier = Modifier
                            .offset(x = cellWidth * clamped.col, y = cellHeight * clamped.row)
                            .size(width = wDp, height = hDp)
                            .zIndex(clamped.zOrder.toFloat()),
                    )
                }
            }
        }

        // Home icons + folders grid sitting cleanly above the Floating Pill Dock
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(if (widgets.isNotEmpty()) 0.45f else 1f)
                .padding(horizontal = 14.dp, vertical = 6.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(safeCols),
                userScrollEnabled = false,
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(
                    items = homeFolders,
                    key = { "folder:${it.id}" },
                ) { folder ->
                    val fApps = folder.appKeys.mapNotNull { appsByKey[it] }
                    HomeFolderTile(
                        folder = folder,
                        folderApps = fApps,
                        coverBehavior = settings.coverFolderBehavior,
                        showLabel = settings.showHomeLabels,
                        iconScale = settings.iconScale,
                        iconPackPackage = settings.iconPackPackage,
                        forceMonochromeIcons = settings.forceMonochromeIcons,
                        iconCache = iconCache,
                        loadDrawable = loadDrawable,
                        onLaunchFirstApp = onLaunchApp,
                        onExpandFolder = { onExpandFolder(folder.id) },
                    )
                }

                val remainingSlots = (safeCols * 3 - homeFolders.size).coerceAtLeast(0)
                items(
                    items = homeGridApps.take(remainingSlots),
                    key = { it.stableKey },
                ) { entry ->
                    AppIconTile(
                        entry = entry,
                        iconCache = iconCache,
                        loadDrawable = loadDrawable,
                        iconScale = settings.iconScale,
                        showLabel = settings.showHomeLabels,
                        iconPackPackage = settings.iconPackPackage,
                        forcedMonochrome = settings.forceMonochromeIcons,
                        onClick = { onLaunchApp(entry) },
                        onLongClick = { onLongPressApp(entry) },
                    )
                }
            }
        }
    }
}

@Composable
private fun LeftWorkspacePage(
    mode: LeftPageMode,
    widgets: List<WidgetPlacement>,
    settings: LauncherSettings,
    widgetHost: LauncherAppWidgetHost,
    editingWidgetId: Int?,
    onEnterWidgetEdit: (Int) -> Unit,
    onExitWidgetEdit: () -> Unit,
    onResizeWidget: (Int, Int, Int) -> Unit,
    onBringWidgetToFront: (Int) -> Unit,
    onRemoveWidget: (Int) -> Unit,
    onAddWidgetClick: () -> Unit,
    onOpenDiscover: () -> Unit,
) {
    if (mode == LeftPageMode.DISCOVER_SHORTCUT) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(cornerRadius = 30.dp, elevation = 12.dp)
                    .clickable(onClick = onOpenDiscover)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(Icons.Rounded.Explore, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
                Spacer(Modifier.height(10.dp))
                Text("Google Discover", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Tap to launch Google Discover feed",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                )
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (settings.reducedWidgetPadding) 4.dp else 14.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Widget Deck",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                )
                IconButton(
                    onClick = onAddWidgetClick,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f)),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add widget", tint = Color.White)
                }
            }
            if (widgets.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Tap + to pin resizable widgets to your custom left page",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.68f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp),
                    )
                }
            } else {
                val safeCols = settings.homeColumns.coerceIn(4, 6)
                val safeRows = settings.homeRows.coerceIn(5, 7)
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    val cellWidth = maxWidth / safeCols
                    val cellHeight = (maxHeight / safeRows).coerceAtLeast(62.dp)
                    widgets.forEach { placement ->
                        val clamped = placement.clampedToGrid(safeCols, safeRows)
                        val wDp = cellWidth * clamped.spanCols
                        val hDp = cellHeight * clamped.spanRows
                        WidgetHostCard(
                            placement = clamped,
                            widgetHost = widgetHost,
                            reducedPadding = settings.reducedWidgetPadding,
                            isEditing = editingWidgetId == clamped.appWidgetId,
                            widthDp = wDp,
                            heightDp = hDp,
                            onEnterEdit = { onEnterWidgetEdit(clamped.appWidgetId) },
                            onExitEdit = onExitWidgetEdit,
                            onResize = { dc, dr -> onResizeWidget(clamped.appWidgetId, dc, dr) },
                            onBringToFront = { onBringWidgetToFront(clamped.appWidgetId) },
                            onRemove = { onRemoveWidget(clamped.appWidgetId) },
                            modifier = Modifier
                                .offset(x = cellWidth * clamped.col, y = cellHeight * clamped.row)
                                .size(width = wDp, height = hDp)
                                .zIndex(clamped.zOrder.toFloat()),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HiddenVaultSheet(
    apps: List<AppEntry>,
    hiddenPackages: Set<String>,
    iconCache: BoundedIconCache,
    loadDrawable: suspend (AppEntry, Int, String?) -> Drawable?,
    onLaunchApp: (AppEntry) -> Unit,
    onUnhide: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(onClick = onDismiss)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .liquidGlass(cornerRadius = 30.dp, elevation = 20.dp)
                .clickable(enabled = false) {}
                .padding(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Hidden & Locked", style = MaterialTheme.typography.titleMedium, color = Color.White)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                }
            }
            if (apps.isEmpty()) {
                Text(
                    text = "No hidden or locked apps.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.padding(vertical = 20.dp),
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(top = 10.dp),
                ) {
                    items(apps, key = { it.stableKey }) { entry ->
                        AppIconTile(
                            entry = entry,
                            iconCache = iconCache,
                            loadDrawable = loadDrawable,
                            baseIconSize = 46.dp,
                            showLabel = true,
                            onClick = {
                                onLaunchApp(entry)
                                onDismiss()
                            },
                            onLongClick = {
                                if (entry.packageName in hiddenPackages) {
                                    onUnhide(entry.packageName)
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContextMenuItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = tint)
    }
}
