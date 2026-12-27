package com.pixelglass.launcher.ui.components

import android.appwidget.AppWidgetManager
import android.os.Bundle
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FlipToFront
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.pixelglass.launcher.data.model.WidgetPlacement
import com.pixelglass.launcher.system.LauncherAppWidgetHost
import com.pixelglass.launcher.ui.theme.liquidGlass

/**
 * Hosts a live [android.appwidget.AppWidgetHostView] inside Liquid Glass framing with
 * reduced outer edge padding, free-stacking z-order control, and inline resize handles.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WidgetHostCard(
    placement: WidgetPlacement,
    widgetHost: LauncherAppWidgetHost,
    reducedPadding: Boolean,
    isEditing: Boolean,
    widthDp: Dp,
    heightDp: Dp,
    onEnterEdit: () -> Unit,
    onExitEdit: () -> Unit,
    onResize: (spanColsDelta: Int, spanRowsDelta: Int) -> Unit,
    onBringToFront: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val outerPad = if (reducedPadding) 3.dp else 10.dp
    val appWidgetManager = remember(context) { AppWidgetManager.getInstance(context) }
    val providerInfo = remember(placement.appWidgetId, appWidgetManager) {
        runCatching { appWidgetManager.getAppWidgetInfo(placement.appWidgetId) }.getOrNull()
    }

    Box(
        modifier = modifier
            .padding(outerPad)
            .clip(RoundedCornerShape(24.dp))
            .combinedClickable(
                onClick = { if (isEditing) onExitEdit() },
                onLongClick = onEnterEdit,
            ),
    ) {
        if (providerInfo != null) {
            AndroidView(
                factory = { ctx ->
                    widgetHost.createView(ctx.applicationContext, placement.appWidgetId, providerInfo).apply {
                        setAppWidget(placement.appWidgetId, providerInfo)
                        setPadding(0, 0, 0, 0)
                    }
                },
                update = { hostView ->
                    val w = widthDp.value.toInt().coerceAtLeast(60)
                    val h = heightDp.value.toInt().coerceAtLeast(50)
                    val options = Bundle().apply {
                        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, w)
                        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, h)
                        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, w)
                        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, h)
                    }
                    runCatching {
                        hostView.updateAppWidgetSize(
                            options,
                            listOf(android.util.SizeF(w.toFloat(), h.toFloat())),
                        )
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .liquidGlass(cornerRadius = 24.dp, elevation = 4.dp),
            )
        }

        AnimatedVisibility(
            visible = isEditing,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(6.dp),
        ) {
            Row(
                modifier = Modifier
                    .liquidGlass(cornerRadius = 20.dp, shape = CircleShape, elevation = 12.dp)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WidgetToolIcon(Icons.Rounded.Remove, "Narrower") { onResize(-1, 0) }
                WidgetToolIcon(Icons.Rounded.Add, "Wider") { onResize(1, 0) }
                WidgetToolIcon(Icons.Rounded.Remove, "Shorter", tint = Color(0xFFA8C7FA)) { onResize(0, -1) }
                WidgetToolIcon(Icons.Rounded.Add, "Taller", tint = Color(0xFFA8C7FA)) { onResize(0, 1) }
                WidgetToolIcon(Icons.Rounded.FlipToFront, "Bring to front") { onBringToFront() }
                WidgetToolIcon(Icons.Rounded.Delete, "Remove", tint = MaterialTheme.colorScheme.error) { onRemove() }
                WidgetToolIcon(Icons.Rounded.Check, "Done", tint = Color(0xFF81C995)) { onExitEdit() }
            }
        }

        if (isEditing) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)),
            )
        }
    }
}

@Composable
private fun WidgetToolIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color = Color.White,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(32.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(18.dp),
        )
    }
}
