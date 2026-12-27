package com.pixelglass.launcher.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pixelglass.launcher.data.cache.MemorySnapshot
import com.pixelglass.launcher.data.model.AccentHueOverride
import com.pixelglass.launcher.data.model.AppEntry
import com.pixelglass.launcher.data.model.DrawerTabMode
import com.pixelglass.launcher.data.model.GlassIntensity
import com.pixelglass.launcher.data.model.LauncherSettings
import com.pixelglass.launcher.data.model.LeftPageMode
import com.pixelglass.launcher.data.model.QuickContact
import com.pixelglass.launcher.data.model.SearchBehavior
import com.pixelglass.launcher.data.model.SwipeDownAction
import com.pixelglass.launcher.data.repository.IconPackInfo
import com.pixelglass.launcher.system.ScreenLockAccessibilityService
import com.pixelglass.launcher.system.SystemIntents
import com.pixelglass.launcher.ui.theme.liquidGlass
import kotlin.math.roundToInt

/**
 * Full Material 3 Expressive × Liquid Glass Settings screen covering every community upgrade,
 * Android 17 privacy/Contacts Picker controls, Accessibility status, and MemoryLimiter diagnostics.
 */
@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    allApps: List<AppEntry>,
    iconPacks: List<IconPackInfo>,
    quickContacts: List<QuickContact>,
    memorySnapshot: MemorySnapshot,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onPickContacts: () -> Unit,
    onRemoveQuickContact: (lookupKey: String) -> Unit,
    onClearQuickContacts: () -> Unit,
    onClearIconCache: () -> Unit,
    onRefreshDiagnostics: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var showHiddenAppsDialog by remember { mutableStateOf(false) }
    val accessibilityActive = ScreenLockAccessibilityService.isEnabled()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.50f))
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 10.dp)
                .liquidGlass(cornerRadius = 32.dp, elevation = 20.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Text(
                    text = "Pixel Glass Settings",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                )
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // 1. Home Screen & Layout
                item(key = "home_layout") {
                    SettingsSectionCard("Home Screen & Layout") {
                        SliderRow(
                            label = "Home Columns",
                            valueText = "${settings.homeColumns}",
                            value = settings.homeColumns.toFloat(),
                            valueRange = 4f..6f,
                            steps = 1,
                            onValueChange = { v -> onUpdateSettings { it.copy(homeColumns = v.roundToInt()) } },
                        )
                        SliderRow(
                            label = "Home Rows",
                            valueText = "${settings.homeRows}",
                            value = settings.homeRows.toFloat(),
                            valueRange = 5f..7f,
                            steps = 1,
                            onValueChange = { v -> onUpdateSettings { it.copy(homeRows = v.roundToInt()) } },
                        )
                        SwitchRow(
                            title = "Show At a Glance header",
                            subtitle = "Date, Weather, and Alarm chips at top of home screen",
                            checked = settings.showAtAGlance,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(showAtAGlance = v) } },
                        )
                        EnumChipsRow(
                            title = "Left-most page",
                            values = LeftPageMode.entries,
                            selected = settings.leftPageMode,
                            label = { it.label },
                            onSelect = { mode -> onUpdateSettings { it.copy(leftPageMode = mode) } },
                        )
                        SwitchRow(
                            title = "Reduced widget edge padding",
                            subtitle = "Sit widgets closer to Pixel 11 Pro screen edges",
                            checked = settings.reducedWidgetPadding,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(reducedWidgetPadding = v) } },
                        )
                        SliderRow(
                            label = "Folder Grid Size",
                            valueText = "${settings.folderGridSize}×${settings.folderGridSize}",
                            value = settings.folderGridSize.toFloat(),
                            valueRange = 2f..4f,
                            steps = 1,
                            onValueChange = { v -> onUpdateSettings { it.copy(folderGridSize = v.roundToInt()) } },
                        )
                        SwitchRow(
                            title = "Cover-Folder behavior",
                            subtitle = "Tap folder to launch first app · swipe up to expand",
                            checked = settings.coverFolderBehavior,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(coverFolderBehavior = v) } },
                        )
                    }
                }

                // 2. Floating Pill Dock & Gemini Search
                item(key = "dock_search") {
                    SettingsSectionCard("Floating Pill Dock & Gemini Search") {
                        EnumChipsRow(
                            title = "Dock apps per row",
                            values = listOf(4, 5),
                            selected = settings.dockCapacity,
                            label = { "$it icons" },
                            onSelect = { cap -> onUpdateSettings { it.copy(dockCapacity = cap) } },
                        )
                        SwitchRow(
                            title = "Dock horizontal pagination",
                            subtitle = "Swipe the pill dock to reveal a second row of apps",
                            checked = settings.enableDockPagination,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(enableDockPagination = v) } },
                        )
                        SwitchRow(
                            title = "Show dock icon labels",
                            checked = settings.showDockLabels,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(showDockLabels = v) } },
                        )
                        EnumChipsRow(
                            title = "Bottom search pill action",
                            values = SearchBehavior.entries,
                            selected = settings.searchBehavior,
                            label = { it.label },
                            onSelect = { b -> onUpdateSettings { it.copy(searchBehavior = b) } },
                        )
                    }
                }

                // 3. Icons & Liquid Glass Appearance
                item(key = "icons_appearance") {
                    SettingsSectionCard("Icons & Liquid Glass Appearance") {
                        SliderRow(
                            label = "Icon Scale",
                            valueText = "${(settings.iconScale * 100).roundToInt()}%",
                            value = settings.iconScale,
                            valueRange = 0.75f..1.25f,
                            steps = 9,
                            onValueChange = { v -> onUpdateSettings { it.copy(iconScale = (v * 20).roundToInt() / 20f) } },
                        )
                        SwitchRow(
                            title = "Home icon labels",
                            checked = settings.showHomeLabels,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(showHomeLabels = v) } },
                        )
                        SwitchRow(
                            title = "App drawer icon labels",
                            checked = settings.showDrawerLabels,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(showDrawerLabels = v) } },
                        )
                        SwitchRow(
                            title = "Forced monochrome themed icons",
                            subtitle = "Automatically theme unsupported app icons using Material You colors",
                            checked = settings.forceMonochromeIcons,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(forceMonochromeIcons = v) } },
                        )
                        IconPackSelector(
                            iconPacks = iconPacks,
                            selectedPackage = settings.iconPackPackage,
                            onSelect = { pkg -> onUpdateSettings { it.copy(iconPackPackage = pkg) } },
                        )
                        EnumChipsRow(
                            title = "Liquid Glass intensity",
                            values = GlassIntensity.entries,
                            selected = settings.glassIntensity,
                            label = { it.label },
                            onSelect = { g -> onUpdateSettings { it.copy(glassIntensity = g) } },
                        )
                        EnumChipsRow(
                            title = "Accent hue override",
                            values = AccentHueOverride.entries,
                            selected = settings.accentHueOverride,
                            label = { it.label },
                            onSelect = { h -> onUpdateSettings { it.copy(accentHueOverride = h) } },
                        )
                    }
                }

                // 4. App Drawer & Android 17 Privacy
                item(key = "drawer_privacy") {
                    SettingsSectionCard("App Drawer & Android 17 Privacy") {
                        SliderRow(
                            label = "Drawer Columns",
                            valueText = "${settings.drawerColumns}",
                            value = settings.drawerColumns.toFloat(),
                            valueRange = 4f..6f,
                            steps = 1,
                            onValueChange = { v -> onUpdateSettings { it.copy(drawerColumns = v.roundToInt()) } },
                        )
                        EnumChipsRow(
                            title = "Drawer organization",
                            values = DrawerTabMode.entries,
                            selected = settings.drawerTabMode,
                            label = { it.label },
                            onSelect = { m -> onUpdateSettings { it.copy(drawerTabMode = m) } },
                        )
                        SwitchRow(
                            title = "Show locked / private apps in drawer",
                            subtitle = "Respects Android 17 App Lock & Private Space status",
                            checked = settings.showLockedAppsInDrawer,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(showLockedAppsInDrawer = v) } },
                        )
                        ActionRow(
                            icon = Icons.Rounded.Lock,
                            title = "Manage hidden apps",
                            subtitle = "${settings.hiddenPackages.size} hidden",
                            onClick = { showHiddenAppsDialog = true },
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Security, contentDescription = null, tint = Color(0xFF81C995), modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Quick Contacts (Zero READ_CONTACTS)",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = Color.White,
                                    )
                                }
                                Text(
                                    text = "Uses Android 17 session-only Contacts Picker · ${quickContacts.size} shared",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.65f),
                                )
                            }
                            TextButton(onClick = onPickContacts) {
                                Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add")
                            }
                        }
                        if (quickContacts.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                quickContacts.forEach { contact ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color.White.copy(alpha = 0.08f))
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(contact.displayName, style = MaterialTheme.typography.bodySmall, color = Color.White)
                                            Text(
                                                contact.phoneNumber ?: contact.email ?: "",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.62f),
                                            )
                                        }
                                        IconButton(
                                            onClick = { onRemoveQuickContact(contact.lookupKey) },
                                            modifier = Modifier.size(28.dp),
                                        ) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Remove", tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                                TextButton(onClick = onClearQuickContacts) {
                                    Text("Clear all shared contacts")
                                }
                            }
                        }
                    }
                }

                // 5. Gestures
                item(key = "gestures") {
                    SettingsSectionCard("Gestures") {
                        SwitchRow(
                            title = "Double-tap empty space to lock",
                            checked = settings.doubleTapToLock,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(doubleTapToLock = v) } },
                        )
                        ActionRow(
                            icon = if (accessibilityActive) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                            iconTint = if (accessibilityActive) Color(0xFF81C995) else Color(0xFFFFD670),
                            title = if (accessibilityActive) "Accessibility Lock Service: Active" else "Accessibility Lock Service: Off",
                            subtitle = "Tap to open Accessibility Settings (no screen content is read)",
                            onClick = { SystemIntents.openAccessibilitySettings(context) },
                        )
                        EnumChipsRow(
                            title = "Swipe down anywhere",
                            values = SwipeDownAction.entries,
                            selected = settings.swipeDownAction,
                            label = { it.label },
                            onSelect = { a -> onUpdateSettings { it.copy(swipeDownAction = a) } },
                        )
                        SwitchRow(
                            title = "Swipe up anywhere for App Drawer",
                            checked = settings.swipeUpForDrawer,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(swipeUpForDrawer = v) } },
                        )
                    }
                }

                // 6. System & Android 17 MemoryLimiter Diagnostics
                item(key = "diagnostics") {
                    SettingsSectionCard("System & MemoryLimiter Diagnostics") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Memory, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Icon Cache: ${memorySnapshot.iconCacheStats.sizeKb / 1024f} / ${memorySnapshot.iconCacheStats.maxSizeKb / 1024f} MB " +
                                    "(${memorySnapshot.iconCacheStats.hitRatePercent}% hit · ${memorySnapshot.iconCacheStats.entryCount} icons)",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                            )
                        }
                        Text(
                            text = "JVM Heap: ${"%.1f".format(memorySnapshot.usedHeapMb)} / ${"%.0f".format(memorySnapshot.maxHeapMb)} MB · " +
                                "Native Heap: ${"%.1f".format(memorySnapshot.nativeHeapMb)} MB",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f),
                        )
                        Text(
                            text = if (memorySnapshot.memoryLimiterKillsCount == 0) {
                                "Android 17 MemoryLimiter exits: 0 (healthy)"
                            } else {
                                "MemoryLimiter exits detected: ${memorySnapshot.memoryLimiterKillsCount} (${memorySnapshot.lastMemoryLimiterReason.orEmpty()})"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (memorySnapshot.memoryLimiterKillsCount == 0) Color(0xFF81C995) else MaterialTheme.colorScheme.error,
                        )
                        ActionRow(
                            icon = Icons.Rounded.CleaningServices,
                            title = "Clear bounded icon cache",
                            subtitle = "Releases cached icon bitmaps immediately",
                            onClick = {
                                onClearIconCache()
                                onRefreshDiagnostics()
                            },
                        )
                        ActionRow(
                            icon = Icons.Rounded.Home,
                            title = "Set as Default Launcher",
                            subtitle = "Open Android Default Home App picker",
                            onClick = { SystemIntents.openHomeSettings(context) },
                        )
                    }
                }

                item(key = "bottom_space") { Spacer(Modifier.height(18.dp)) }
            }
        }
    }

    if (showHiddenAppsDialog) {
        AlertDialog(
            onDismissRequest = { showHiddenAppsDialog = false },
            title = { Text("Hidden Apps") },
            text = {
                LazyColumn(modifier = Modifier.height(340.dp)) {
                    items(allApps, key = { it.stableKey }) { entry ->
                        val isHidden = entry.packageName in settings.hiddenPackages
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onUpdateSettings { current ->
                                        val next = if (isHidden) {
                                            current.hiddenPackages - entry.packageName
                                        } else {
                                            current.hiddenPackages + entry.packageName
                                        }
                                        current.copy(hiddenPackages = next)
                                    }
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = isHidden,
                                onCheckedChange = { checked ->
                                    onUpdateSettings { current ->
                                        val next = if (checked) {
                                            current.hiddenPackages + entry.packageName
                                        } else {
                                            current.hiddenPackages - entry.packageName
                                        }
                                        current.copy(hiddenPackages = next)
                                    }
                                },
                            )
                            Spacer(Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (entry.isSystemLocked || entry.isPrivateProfile) {
                                    Text("System Locked / Private", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHiddenAppsDialog = false }) { Text("Done") }
            },
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.primary,
        )
        content()
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = Color.White)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f))
            }
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun SliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit,
) {
    val sliderState = remember(valueRange, steps) {
        androidx.compose.material3.SliderState(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            steps = steps,
            trackRange = valueRange,
        )
    }
    androidx.compose.runtime.LaunchedEffect(value) {
        if (kotlin.math.abs(sliderState.value - value) > 0.001f) {
            sliderState.value = value.coerceIn(valueRange.start, valueRange.endInclusive)
        }
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = Color.White)
            Text(valueText, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
        Slider(
            state = sliderState,
            onValueChange = { next ->
                sliderState.value = next
                onValueChange(next)
            },
        )
    }
}

@Composable
private fun <T> EnumChipsRow(
    title: String,
    values: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.bodyMedium, color = Color.White)
        Spacer(Modifier.height(4.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(values) { item ->
                FilterChip(
                    selected = item == selected,
                    onClick = { onSelect(item) },
                    label = { Text(label(item), maxLines = 1) },
                )
            }
        }
    }
}

@Composable
private fun IconPackSelector(
    iconPacks: List<IconPackInfo>,
    selectedPackage: String?,
    onSelect: (String?) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text("Icon pack", style = MaterialTheme.typography.bodyMedium, color = Color.White)
        Spacer(Modifier.height(4.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item(key = "system_default") {
                FilterChip(
                    selected = selectedPackage == null,
                    onClick = { onSelect(null) },
                    label = { Text("System Default") },
                )
            }
            items(iconPacks, key = { it.packageName }) { pack ->
                FilterChip(
                    selected = selectedPackage == pack.packageName,
                    onClick = { onSelect(pack.packageName) },
                    label = { Text(pack.label, maxLines = 1) },
                )
            }
        }
        if (iconPacks.isEmpty()) {
            Text(
                text = "Install any ADW/Nova-compatible icon pack to select it here",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.58f),
            )
        }
    }
}

@Composable
private fun ActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = Color.White)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f))
        }
    }
}
