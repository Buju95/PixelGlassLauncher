package com.pixelglass.launcher.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CenterFocusWeak
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pixelglass.launcher.data.model.SearchBehavior
import com.pixelglass.launcher.ui.theme.expressivePressScale
import com.pixelglass.launcher.ui.theme.geminiIridescentBorder
import com.pixelglass.launcher.ui.theme.liquidGlass

/**
 * Gemini-inspired bottom search pill housed in Liquid Glass with an animated AGSL
 * iridescent border glow and quick triggers for Voice Search, Google Lens, and Gemini.
 */
@Composable
fun GeminiSearchPill(
    searchBehavior: SearchBehavior,
    animateBorder: Boolean,
    isFocused: Boolean,
    onBarClick: () -> Unit,
    onVoiceClick: () -> Unit,
    onLensClick: () -> Unit,
    onGeminiClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val barInteraction = remember { MutableInteractionSource() }
    val barPressed by barInteraction.collectIsPressedAsState()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .expressivePressScale(pressed = barPressed, targetScale = 0.97f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .liquidGlass(
                    cornerRadius = 28.dp,
                    shape = CircleShape,
                    elevation = 12.dp,
                    borderWidth = 0.6.dp,
                )
                .geminiIridescentBorder(
                    cornerRadius = 28.dp,
                    isFocused = isFocused || barPressed,
                    animate = animateBorder,
                    strokeWidth = 1.8.dp,
                )
                .clickable(
                    interactionSource = barInteraction,
                    indication = null,
                    onClick = onBarClick,
                )
                .padding(start = 16.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                GeminiSparkleMark(modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(12.dp))
                Text(
                    text = searchBehavior.hint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.84f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                SearchQuickIconButton(
                    icon = Icons.Rounded.Mic,
                    contentDescription = "Voice search",
                    tint = Color.White.copy(alpha = 0.92f),
                    onClick = onVoiceClick,
                )
                SearchQuickIconButton(
                    icon = Icons.Rounded.CenterFocusWeak,
                    contentDescription = "Google Lens",
                    tint = Color.White.copy(alpha = 0.92f),
                    onClick = onLensClick,
                )
                SearchQuickIconButton(
                    icon = Icons.Rounded.AutoAwesome,
                    contentDescription = "Open Gemini",
                    tint = Color(0xFFB6A4FF),
                    onClick = onGeminiClick,
                )
            }
        }
    }
}

@Composable
private fun SearchQuickIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    IconButton(
        onClick = onClick,
        interactionSource = interaction,
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .expressivePressScale(pressed = pressed, targetScale = 0.84f),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun GeminiSparkleMark(modifier: Modifier = Modifier) {
    val gradient = remember {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF4285F4),
                Color(0xFF8B7DF7),
                Color(0xFFE06C88),
            ),
        )
    }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val path = Path().apply {
            moveTo(cx, 0f)
            cubicTo(cx, cy * 0.72f, cx + (w - cx) * 0.28f, cy, w, cy)
            cubicTo(cx + (w - cx) * 0.28f, cy, cx, cy + (h - cy) * 0.28f, cx, h)
            cubicTo(cx, cy + (h - cy) * 0.28f, cx * 0.72f, cy, 0f, cy)
            cubicTo(cx * 0.72f, cy, cx, cy * 0.72f, cx, 0f)
            close()
        }
        drawPath(path = path, brush = gradient)
    }
}
