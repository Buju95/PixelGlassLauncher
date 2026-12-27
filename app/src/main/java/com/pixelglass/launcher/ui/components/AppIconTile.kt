package com.pixelglass.launcher.ui.components

import android.graphics.drawable.Drawable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pixelglass.launcher.data.cache.BoundedIconCache
import com.pixelglass.launcher.data.cache.IconCacheKey
import com.pixelglass.launcher.data.model.AppEntry
import com.pixelglass.launcher.ui.theme.expressivePressScale

/**
 * Reusable high-efficiency app tile tuned for 120Hz scrolling.
 * Uses bounded async icon caching, expressive spring press feedback, optional themed monochrome
 * rendering, and suspended/locked badges.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIconTile(
    entry: AppEntry,
    iconCache: BoundedIconCache,
    loadDrawable: suspend (AppEntry, Int, String?) -> Drawable?,
    modifier: Modifier = Modifier,
    baseIconSize: Dp = 52.dp,
    iconScale: Float = 1.0f,
    showLabel: Boolean = true,
    iconPackPackage: String? = null,
    forcedMonochrome: Boolean = false,
    labelColor: Color = Color.White,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val densityDpi = context.resources.displayMetrics.densityDpi

    val clampedScale = iconScale.coerceIn(0.75f, 1.25f)
    val effectiveSize = (baseIconSize * clampedScale).coerceIn(36.dp, 68.dp)
    val targetPx = with(density) { (effectiveSize * 1.15f).roundToPx().coerceIn(64, 224) }

    val containerArgb = MaterialTheme.colorScheme.primaryContainer.toArgb()
    val foregroundArgb = MaterialTheme.colorScheme.onPrimaryContainer.toArgb()

    val cacheKey = remember(
        entry.componentKey,
        entry.userSerialNumber,
        iconPackPackage,
        forcedMonochrome,
        containerArgb,
        foregroundArgb,
        targetPx,
    ) {
        IconCacheKey(
            componentKey = entry.componentKey,
            userSerialNumber = entry.userSerialNumber,
            iconPackPackage = if (forcedMonochrome) null else iconPackPackage,
            forcedMonochrome = forcedMonochrome,
            containerColorArgb = if (forcedMonochrome) containerArgb else 0,
            foregroundColorArgb = if (forcedMonochrome) foregroundArgb else 0,
            targetSizePx = targetPx,
        )
    }

    val iconBitmap by produceState<ImageBitmap?>(
        initialValue = iconCache.getCached(cacheKey),
        key1 = cacheKey,
    ) {
        if (value == null) {
            value = iconCache.loadIcon(cacheKey) {
                loadDrawable(entry, densityDpi, cacheKey.iconPackPackage)
            }
        }
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Column(
        modifier = modifier
            .expressivePressScale(pressed = isPressed, targetScale = 0.90f)
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick?.let { callback ->
                    {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        callback()
                    }
                },
            )
            .padding(horizontal = 2.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(effectiveSize)
                .alpha(if (entry.isSuspended) 0.55f else 1f),
            contentAlignment = Alignment.Center,
        ) {
            val bitmap = iconBitmap
            if (bitmap != null) {
                Image(
                    bitmap = bitmap,
                    contentDescription = entry.label,
                    modifier = Modifier
                        .size(effectiveSize)
                        .clip(RoundedCornerShape(effectiveSize * 0.28f)),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(effectiveSize)
                        .clip(RoundedCornerShape(effectiveSize * 0.28f))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.55f)),
                )
            }

            if (entry.isSystemLocked || entry.isPrivateProfile) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Locked",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(11.dp),
                    )
                }
            } else if (entry.isSuspended) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PauseCircle,
                        contentDescription = "Paused",
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }

        if (showLabel) {
            Spacer(Modifier.height(5.dp))
            Text(
                text = entry.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.58f),
                        offset = Offset(0f, 1.5f),
                        blurRadius = 5f,
                    ),
                ),
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
