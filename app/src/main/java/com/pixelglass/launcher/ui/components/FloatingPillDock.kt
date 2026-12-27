package com.pixelglass.launcher.ui.components

import android.graphics.drawable.Drawable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.pixelglass.launcher.data.cache.BoundedIconCache
import com.pixelglass.launcher.data.model.AppEntry
import com.pixelglass.launcher.ui.theme.liquidGlass

/**
 * Floating translucent Liquid Glass pill dock supporting 4-5 apps per page,
 * long-press drag-to-reorder with spring lift, and optional horizontal swipe pagination.
 */
@Composable
fun FloatingPillDock(
    dockApps: List<AppEntry>,
    dockCapacity: Int,
    enablePagination: Boolean,
    showLabels: Boolean,
    iconScale: Float,
    iconPackPackage: String?,
    forceMonochromeIcons: Boolean,
    iconCache: BoundedIconCache,
    loadDrawable: suspend (AppEntry, Int, String?) -> Drawable?,
    onLaunchApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onReorderDock: (fromIndex: Int, toIndex: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val safeCapacity = dockCapacity.coerceIn(4, 5)
    val pageCount = if (enablePagination && dockApps.size > safeCapacity) {
        ((dockApps.size + safeCapacity - 1) / safeCapacity).coerceAtLeast(1)
    } else {
        1
    }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { pageCount })

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .liquidGlass(
                    cornerRadius = 34.dp,
                    shape = RoundedCornerShape(34.dp),
                    elevation = 14.dp,
                    borderWidth = 1.dp,
                )
                .padding(horizontal = 10.dp, vertical = if (showLabels) 8.dp else 10.dp),
        ) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = pageCount > 1,
                modifier = Modifier.fillMaxWidth(),
            ) { pageIndex ->
                val startIdx = pageIndex * safeCapacity
                val pageItems = dockApps.subList(
                    fromIndex = startIdx.coerceAtMost(dockApps.size),
                    toIndex = (startIdx + safeCapacity).coerceAtMost(dockApps.size),
                )
                DockPageRow(
                    items = pageItems,
                    slotCount = safeCapacity,
                    globalStartIndex = startIdx,
                    showLabels = showLabels,
                    iconScale = iconScale,
                    iconPackPackage = iconPackPackage,
                    forceMonochromeIcons = forceMonochromeIcons,
                    iconCache = iconCache,
                    loadDrawable = loadDrawable,
                    onLaunchApp = onLaunchApp,
                    onLongPressApp = onLongPressApp,
                    onReorderDock = onReorderDock,
                )
            }
        }

        if (pageCount > 1) {
            Spacer(Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(pageCount) { index ->
                    val selected = pagerState.currentPage == index
                    val width by animateDpAsState(
                        targetValue = if (selected) 16.dp else 6.dp,
                        animationSpec = spring(dampingRatio = 0.7f, stiffness = 420f),
                        label = "dockDotWidth",
                    )
                    val color by animateColorAsState(
                        targetValue = if (selected) Color.White.copy(alpha = 0.92f) else Color.White.copy(alpha = 0.36f),
                        label = "dockDotColor",
                    )
                    Box(
                        modifier = Modifier
                            .height(5.dp)
                            .width(width)
                            .clip(CircleShape)
                            .background(color),
                    )
                }
            }
        }
    }
}

@Composable
private fun DockPageRow(
    items: List<AppEntry>,
    slotCount: Int,
    globalStartIndex: Int,
    showLabels: Boolean,
    iconScale: Float,
    iconPackPackage: String?,
    forceMonochromeIcons: Boolean,
    iconCache: BoundedIconCache,
    loadDrawable: suspend (AppEntry, Int, String?) -> Drawable?,
    onLaunchApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onReorderDock: (fromIndex: Int, toIndex: Int) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    var draggedLocalIndex by remember { mutableIntStateOf(-1) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val slotWidthPx = with(density) { (maxWidth / slotCount).toPx() }.coerceAtLeast(1f)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { localIndex, entry ->
                val isDragging = draggedLocalIndex == localIndex
                val liftScale by animateFloatAsState(
                    targetValue = if (isDragging) 1.14f else 1f,
                    animationSpec = spring(dampingRatio = 0.65f, stiffness = 460f),
                    label = "dockLiftScale",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .zIndex(if (isDragging) 10f else 0f)
                        .graphicsLayer {
                            translationX = if (isDragging) dragOffsetX else 0f
                            scaleX = liftScale
                            scaleY = liftScale
                        }
                        .pointerInput(localIndex, items.size, slotWidthPx) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    draggedLocalIndex = localIndex
                                    dragOffsetX = 0f
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                },
                                onDragEnd = {
                                    if (draggedLocalIndex >= 0) {
                                        val targetLocal = computeTargetSlotIndex(
                                            currentSlot = draggedLocalIndex,
                                            dragDeltaPx = dragOffsetX,
                                            slotWidthPx = slotWidthPx,
                                            itemCount = items.size,
                                        )
                                        if (targetLocal != draggedLocalIndex) {
                                            onReorderDock(
                                                globalStartIndex + draggedLocalIndex,
                                                globalStartIndex + targetLocal,
                                            )
                                        }
                                    }
                                    draggedLocalIndex = -1
                                    dragOffsetX = 0f
                                },
                                onDragCancel = {
                                    draggedLocalIndex = -1
                                    dragOffsetX = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragOffsetX += dragAmount.x
                                },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    AppIconTile(
                        entry = entry,
                        iconCache = iconCache,
                        loadDrawable = loadDrawable,
                        baseIconSize = 50.dp,
                        iconScale = iconScale,
                        showLabel = showLabels,
                        iconPackPackage = iconPackPackage,
                        forcedMonochrome = forceMonochromeIcons,
                        onClick = { onLaunchApp(entry) },
                        onLongClick = { onLongPressApp(entry) },
                    )
                }
            }

            repeat((slotCount - items.size).coerceAtLeast(0)) {
                Spacer(Modifier.weight(1f))
            }
        }
    }
}

/**
 * Pure helper mapping a horizontal drag delta inside the pill dock to a clamped target slot index.
 */
fun computeTargetSlotIndex(
    currentSlot: Int,
    dragDeltaPx: Float,
    slotWidthPx: Float,
    itemCount: Int,
): Int {
    if (itemCount <= 1 || slotWidthPx <= 0f) return currentSlot.coerceAtLeast(0)
    val slotShift = kotlin.math.round(dragDeltaPx / slotWidthPx).toInt()
    return (currentSlot + slotShift).coerceIn(0, itemCount - 1)
}
