package com.pixelglass.launcher.ui.components

import android.graphics.drawable.Drawable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pixelglass.launcher.data.cache.BoundedIconCache
import com.pixelglass.launcher.data.cache.IconCacheKey
import com.pixelglass.launcher.data.model.AppEntry
import com.pixelglass.launcher.data.model.HomeFolder
import com.pixelglass.launcher.ui.theme.liquidGlass

/**
 * Home screen folder tile supporting both standard expansion and Cover-Folder behavior
 * (single-tap launches the first app; swipe-up or long-press expands the Liquid Glass folder).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeFolderTile(
    folder: HomeFolder,
    folderApps: List<AppEntry>,
    coverBehavior: Boolean,
    showLabel: Boolean,
    iconScale: Float,
    iconPackPackage: String?,
    forceMonochromeIcons: Boolean,
    iconCache: BoundedIconCache,
    loadDrawable: suspend (AppEntry, Int, String?) -> Drawable?,
    onLaunchFirstApp: (AppEntry) -> Unit,
    onExpandFolder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val effectiveSize = (52.dp * iconScale.coerceIn(0.75f, 1.25f)).coerceIn(38.dp, 68.dp)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .pointerInput(coverBehavior, folder.id) {
                if (coverBehavior) {
                    var dragY = 0f
                    detectVerticalDragGestures(
                        onDragStart = { dragY = 0f },
                        onVerticalDrag = { _, amount ->
                            dragY += amount
                            if (dragY < -28f) {
                                dragY = 0f
                                onExpandFolder()
                            }
                        },
                    )
                }
            }
            .combinedClickable(
                onClick = {
                    if (coverBehavior && folderApps.isNotEmpty()) {
                        onLaunchFirstApp(folderApps.first())
                    } else {
                        onExpandFolder()
                    }
                },
                onLongClick = onExpandFolder,
            )
            .padding(horizontal = 2.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(effectiveSize)
                .liquidGlass(
                    cornerRadius = effectiveSize * 0.30f,
                    elevation = 6.dp,
                    borderWidth = 0.9.dp,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (coverBehavior && folderApps.isNotEmpty()) {
                MiniAppIcon(
                    entry = folderApps.first(),
                    sizeDp = effectiveSize * 0.78f,
                    iconPackPackage = iconPackPackage,
                    forceMonochrome = forceMonochromeIcons,
                    iconCache = iconCache,
                    loadDrawable = loadDrawable,
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(2.dp)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.92f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Layers,
                        contentDescription = "Swipe up to expand folder",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(10.dp),
                    )
                }
            } else {
                val preview = folderApps.take(4)
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        preview.getOrNull(0)?.let {
                            MiniAppIcon(it, effectiveSize * 0.34f, iconPackPackage, forceMonochromeIcons, iconCache, loadDrawable)
                        }
                        preview.getOrNull(1)?.let {
                            MiniAppIcon(it, effectiveSize * 0.34f, iconPackPackage, forceMonochromeIcons, iconCache, loadDrawable)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        preview.getOrNull(2)?.let {
                            MiniAppIcon(it, effectiveSize * 0.34f, iconPackPackage, forceMonochromeIcons, iconCache, loadDrawable)
                        }
                        preview.getOrNull(3)?.let {
                            MiniAppIcon(it, effectiveSize * 0.34f, iconPackPackage, forceMonochromeIcons, iconCache, loadDrawable)
                        }
                    }
                }
            }
        }

        if (showLabel) {
            Spacer(Modifier.height(5.dp))
            Text(
                text = folder.title,
                style = MaterialTheme.typography.labelSmall.copy(
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.58f),
                        offset = Offset(0f, 1.5f),
                        blurRadius = 5f,
                    ),
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun MiniAppIcon(
    entry: AppEntry,
    sizeDp: androidx.compose.ui.unit.Dp,
    iconPackPackage: String?,
    forceMonochrome: Boolean,
    iconCache: BoundedIconCache,
    loadDrawable: suspend (AppEntry, Int, String?) -> Drawable?,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val targetPx = with(density) { sizeDp.roundToPx().coerceIn(48, 160) }
    val containerArgb = MaterialTheme.colorScheme.primaryContainer.toArgb()
    val foregroundArgb = MaterialTheme.colorScheme.onPrimaryContainer.toArgb()
    val key = remember(entry.stableKey, iconPackPackage, forceMonochrome, targetPx, containerArgb, foregroundArgb) {
        IconCacheKey(
            componentKey = entry.componentKey,
            userSerialNumber = entry.userSerialNumber,
            iconPackPackage = if (forceMonochrome) null else iconPackPackage,
            forcedMonochrome = forceMonochrome,
            containerColorArgb = if (forceMonochrome) containerArgb else 0,
            foregroundColorArgb = if (forceMonochrome) foregroundArgb else 0,
            targetSizePx = targetPx,
        )
    }
    val bmp by produceState<ImageBitmap?>(initialValue = iconCache.getCached(key), key1 = key) {
        if (value == null) {
            value = iconCache.loadIcon(key) {
                loadDrawable(entry, context.resources.displayMetrics.densityDpi, key.iconPackPackage)
            }
        }
    }
    val loaded = bmp
    if (loaded != null) {
        Image(
            bitmap = loaded,
            contentDescription = entry.label,
            modifier = Modifier
                .size(sizeDp)
                .clip(RoundedCornerShape(sizeDp * 0.25f)),
        )
    } else {
        Box(
            modifier = Modifier
                .size(sizeDp)
                .clip(RoundedCornerShape(sizeDp * 0.25f))
                .background(Color.White.copy(alpha = 0.20f)),
        )
    }
}

/**
 * Full frosted Liquid Glass expanded folder overlay with editable title, customizable grid size
 * (2×2, 3×3, 4×4), add/remove actions, and spring feel.
 */
@Composable
fun ExpandedFolderOverlay(
    folder: HomeFolder,
    folderApps: List<AppEntry>,
    folderGridSize: Int,
    iconScale: Float,
    iconPackPackage: String?,
    forceMonochromeIcons: Boolean,
    iconCache: BoundedIconCache,
    loadDrawable: suspend (AppEntry, Int, String?) -> Drawable?,
    onRenameFolder: (String) -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onRemoveAppFromFolder: (AppEntry) -> Unit,
    onAddAppsClick: () -> Unit,
    onDeleteFolder: () -> Unit,
    onDismiss: () -> Unit,
) {
    val titleState = rememberTextFieldState(initialText = folder.title)
    LaunchedEffect(titleState.text) {
        val next = titleState.text.toString()
        if (next.isNotBlank() && next != folder.title) {
            onRenameFolder(next)
        }
    }

    val safeGrid = folderGridSize.coerceIn(2, 4)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.36f))
            .clickable(onClick = onDismiss)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .liquidGlass(cornerRadius = 32.dp, elevation = 22.dp)
                .clickable(enabled = false) {}
                .padding(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                BasicTextField(
                    state = titleState,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    textStyle = MaterialTheme.typography.titleLarge.copy(
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onAddAppsClick) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add app to folder", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onDeleteFolder) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete folder", tint = MaterialTheme.colorScheme.error)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close folder", tint = Color.White)
                }
            }

            Spacer(Modifier.height(14.dp))

            if (folderApps.isEmpty()) {
                Text(
                    text = "Tap + to add apps to this folder",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                )
            } else {
                val rows = (folderApps.size + safeGrid - 1) / safeGrid
                val maxHeight = (rows.coerceAtMost(4) * 92).dp
                LazyVerticalGrid(
                    columns = GridCells.Fixed(safeGrid),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(maxHeight),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(
                        items = folderApps,
                        key = { it.stableKey },
                    ) { entry ->
                        AppIconTile(
                            entry = entry,
                            iconCache = iconCache,
                            loadDrawable = loadDrawable,
                            baseIconSize = 48.dp,
                            iconScale = iconScale,
                            showLabel = true,
                            iconPackPackage = iconPackPackage,
                            forcedMonochrome = forceMonochromeIcons,
                            onClick = {
                                onLaunchApp(entry)
                                onDismiss()
                            },
                            onLongClick = { onRemoveAppFromFolder(entry) },
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(
                text = "Long-press an app to remove it from this folder",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.56f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
