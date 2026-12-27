package com.pixelglass.launcher.ui.screens

import android.graphics.drawable.Drawable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pixelglass.launcher.data.cache.BoundedIconCache
import com.pixelglass.launcher.data.model.AppCategory
import com.pixelglass.launcher.data.model.AppEntry
import com.pixelglass.launcher.data.model.CustomDrawerFolder
import com.pixelglass.launcher.data.model.DrawerTabMode
import com.pixelglass.launcher.data.model.LauncherSettings
import com.pixelglass.launcher.ui.components.AppIconTile
import com.pixelglass.launcher.ui.theme.liquidGlass

/**
 * Full-featured Liquid Glass App Drawer with:
 * - Instant Compose 1.13 TextFieldState search filtering
 * - Category tabs or Custom Drawer Folders organization
 * - Hidden apps & Android 17 App Lock / Private Space filtering with credential-gated Vault access
 */
@Composable
fun AppDrawerSheet(
    allApps: List<AppEntry>,
    customFolders: List<CustomDrawerFolder>,
    settings: LauncherSettings,
    iconCache: BoundedIconCache,
    loadDrawable: suspend (AppEntry, Int, String?) -> Drawable?,
    onLaunchApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onCreateDrawerFolder: (title: String) -> Unit,
    onDeleteDrawerFolder: (folderId: String) -> Unit,
    onOpenVault: () -> Unit,
    onPickContacts: () -> Unit,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val searchState = rememberTextFieldState()
    var selectedCategory by remember { mutableStateOf(AppCategory.ALL) }
    var selectedFolderId by remember { mutableStateOf<String?>(null) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }

    val visibleApps = remember(allApps, settings.hiddenPackages, settings.showLockedAppsInDrawer) {
        allApps.filter { app ->
            val hidden = app.packageName in settings.hiddenPackages
            val lockedHidden = (app.isSystemLocked || app.isPrivateProfile) && !settings.showLockedAppsInDrawer
            !hidden && !lockedHidden
        }
    }

    val hiddenOrLockedCount = remember(allApps, settings.hiddenPackages) {
        allApps.count { it.packageName in settings.hiddenPackages || it.isSystemLocked || it.isPrivateProfile }
    }

    val query = searchState.text.toString().trim()
    val filteredApps = remember(visibleApps, selectedCategory, selectedFolderId, customFolders, query) {
        val byFolder = if (selectedFolderId != null) {
            val folder = customFolders.firstOrNull { it.id == selectedFolderId }
            val keys = folder?.appKeys?.toSet().orEmpty()
            visibleApps.filter { it.stableKey in keys }
        } else if (selectedCategory != AppCategory.ALL) {
            visibleApps.filter { it.category == selectedCategory }
        } else {
            visibleApps
        }
        if (query.isEmpty()) byFolder else rankAppSearch(byFolder, query)
    }

    val safeCols = settings.drawerColumns.coerceIn(4, 6)

    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .liquidGlass(cornerRadius = 34.dp, elevation = 18.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Sticky search header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.13f))
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.size(19.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    BasicTextField(
                        state = searchState,
                        lineLimits = TextFieldLineLimits.SingleLine,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier.weight(1f),
                        decorator = { inner ->
                            if (searchState.text.isEmpty()) {
                                Text(
                                    text = "Search apps…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.55f),
                                )
                            }
                            inner()
                        },
                    )
                    if (searchState.text.isNotEmpty()) {
                        IconButton(
                            onClick = { searchState.clearText() },
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                IconButton(onClick = onPickContacts) {
                    Icon(Icons.Rounded.PersonSearch, contentDescription = "Android 17 Contact Picker", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = Color.White)
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close drawer", tint = Color.White)
                }
            }

            // Organization strip: Category Tabs or Custom Drawer Folders
            when (settings.drawerTabMode) {
                DrawerTabMode.CATEGORY_TABS -> {
                    val activeCategories = remember(visibleApps) {
                        buildList {
                            add(AppCategory.ALL)
                            val present = visibleApps.mapTo(HashSet()) { it.category }
                            for (cat in AppCategory.entries) {
                                if (cat != AppCategory.ALL && cat in present) add(cat)
                            }
                        }
                    }
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(activeCategories, key = { it.name }) { category ->
                            val selected = selectedFolderId == null && selectedCategory == category
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedFolderId = null
                                    selectedCategory = category
                                },
                                label = { Text(category.displayName, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = Color.White.copy(alpha = 0.08f),
                                    labelColor = Color.White.copy(alpha = 0.85f),
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.90f),
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                                border = null,
                            )
                        }
                    }
                }
                DrawerTabMode.CUSTOM_FOLDERS -> {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        item(key = "all_apps_chip") {
                            FilterChip(
                                selected = selectedFolderId == null,
                                onClick = { selectedFolderId = null },
                                label = { Text("All") },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = Color.White.copy(alpha = 0.08f),
                                    labelColor = Color.White.copy(alpha = 0.85f),
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.90f),
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                                border = null,
                            )
                        }
                        items(customFolders, key = { it.id }) { folder ->
                            FilterChip(
                                selected = selectedFolderId == folder.id,
                                onClick = { selectedFolderId = folder.id },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Folder, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                trailingIcon = if (selectedFolderId == folder.id) {
                                    {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Delete folder",
                                            modifier = Modifier
                                                .size(15.dp)
                                                .clickable {
                                                    selectedFolderId = null
                                                    onDeleteDrawerFolder(folder.id)
                                                },
                                        )
                                    }
                                } else {
                                    null
                                },
                                label = { Text("${folder.title} (${folder.appKeys.size})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = Color.White.copy(alpha = 0.08f),
                                    labelColor = Color.White.copy(alpha = 0.85f),
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.90f),
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                                border = null,
                            )
                        }
                        item(key = "new_folder_chip") {
                            FilterChip(
                                selected = false,
                                onClick = { showCreateFolderDialog = true },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text("New Folder") },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                    labelColor = Color.White,
                                ),
                                border = null,
                            )
                        }
                    }
                }
                DrawerTabMode.ALL_ONLY -> Unit
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(safeCols),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                items(
                    items = filteredApps,
                    key = { it.stableKey },
                    contentType = { "app" },
                ) { entry ->
                    AppIconTile(
                        entry = entry,
                        iconCache = iconCache,
                        loadDrawable = loadDrawable,
                        iconScale = settings.iconScale,
                        showLabel = settings.showDrawerLabels,
                        iconPackPackage = settings.iconPackPackage,
                        forcedMonochrome = settings.forceMonochromeIcons,
                        onClick = {
                            onLaunchApp(entry)
                            onClose()
                        },
                        onLongClick = { onLongPressApp(entry) },
                    )
                }

                if (hiddenOrLockedCount > 0 || query.equals("#hidden", ignoreCase = true)) {
                    item(span = { GridItemSpan(safeCols) }, key = "vault_footer") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 12.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color.White.copy(alpha = 0.10f))
                                .clickable(onClick = onOpenVault)
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Hidden & Locked ($hiddenOrLockedCount)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                                color = Color.White,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateFolderDialog) {
        var folderTitle by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateFolderDialog = false },
            title = { Text("New Drawer Folder") },
            text = {
                OutlinedTextField(
                    value = folderTitle,
                    onValueChange = { folderTitle = it },
                    label = { Text("Folder name") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = folderTitle.trim()
                        if (trimmed.isNotEmpty()) {
                            onCreateDrawerFolder(trimmed)
                        }
                        showCreateFolderDialog = false
                    },
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateFolderDialog = false }) { Text("Cancel") }
            },
        )
    }
}
