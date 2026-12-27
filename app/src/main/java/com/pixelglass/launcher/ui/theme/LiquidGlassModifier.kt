package com.pixelglass.launcher.ui.theme

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pixelglass.launcher.data.model.GlassIntensity

/**
 * Applies the Liquid Glass × Material 3 Expressive surface aesthetic:
 * soft ambient shadow, AGSL refractive surface shader (with translucent brush fallback),
 * and a 1dp directional specular edge highlight.
 */
fun Modifier.liquidGlass(
    cornerRadius: Dp = 28.dp,
    shape: Shape = RoundedCornerShape(cornerRadius),
    tintColor: Color? = null,
    intensityOverride: GlassIntensity? = null,
    elevation: Dp = 10.dp,
    borderWidth: Dp = 1.dp,
): Modifier = composed {
    val config = LocalGlassConfig.current
    val intensity = intensityOverride ?: config.intensity
    val effectiveTint = tintColor ?: if (config.isDark) {
        Color(0xFF1A1F2B).copy(alpha = intensity.surfaceAlpha + 0.14f)
    } else {
        Color(0xFFF3F6FC).copy(alpha = intensity.surfaceAlpha + 0.24f)
    }
    val specularColor = if (config.isDark) {
        Color.White.copy(alpha = 0.62f)
    } else {
        Color.White.copy(alpha = 0.90f)
    }

    val runtimeShader = remember {
        runCatching { RuntimeShader(LiquidGlassShaders.LIQUID_GLASS_SURFACE_AGSL) }.getOrNull()
    }

    val rimBrush = remember(config.isDark, intensity) {
        if (config.isDark) {
            Brush.linearGradient(
                colorStops = arrayOf(
                    0.0f to Color.White.copy(alpha = 0.42f * intensity.refractionStrength + 0.12f),
                    0.38f to Color.White.copy(alpha = 0.10f),
                    0.72f to Color.White.copy(alpha = 0.05f),
                    1.0f to Color.White.copy(alpha = 0.22f * intensity.refractionStrength + 0.06f),
                ),
            )
        } else {
            Brush.linearGradient(
                colorStops = arrayOf(
                    0.0f to Color.White.copy(alpha = 0.92f),
                    0.45f to Color.White.copy(alpha = 0.35f),
                    1.0f to Color(0xFFB8C6DE).copy(alpha = 0.55f),
                ),
            )
        }
    }

    val ambientShadowColor = Color.Black.copy(alpha = if (config.isDark) 0.42f else 0.18f)
    val spotShadowColor = Color.Black.copy(alpha = if (config.isDark) 0.50f else 0.22f)

    this
        .shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = ambientShadowColor,
            spotColor = spotShadowColor,
        )
        .clip(shape)
        .drawWithCache {
            val radiusPx = cornerRadius.toPx()
            val fallbackBrush = Brush.verticalGradient(
                colors = listOf(
                    effectiveTint.copy(alpha = (effectiveTint.alpha * 1.15f).coerceAtMost(0.88f)),
                    effectiveTint.copy(alpha = (effectiveTint.alpha * 0.90f).coerceAtLeast(0.12f)),
                ),
            )
            val brush = if (runtimeShader != null) {
                runtimeShader.setFloatUniform("iResolution", size.width, size.height)
                runtimeShader.setFloatUniform("iCornerRadius", radiusPx)
                runtimeShader.setColorUniform("iTintColor", effectiveTint.toArgb())
                runtimeShader.setColorUniform("iSpecularColor", specularColor.toArgb())
                runtimeShader.setFloatUniform("iIntensity", intensity.refractionStrength)
                runtimeShader.setFloatUniform("iTime", 0f)
                ShaderBrush(runtimeShader)
            } else {
                fallbackBrush
            }
            onDrawBehind {
                drawRoundRect(
                    brush = brush,
                    cornerRadius = CornerRadius(radiusPx, radiusPx),
                )
            }
        }
        .border(width = borderWidth, brush = rimBrush, shape = shape)
}

/**
 * Renders an animated Gemini-style iridescent border glow around a pill container.
 * Automatically pauses animation when [animate] is false (backgrounded or reduced motion).
 */
fun Modifier.geminiIridescentBorder(
    cornerRadius: Dp = 28.dp,
    isFocused: Boolean = false,
    animate: Boolean = true,
    strokeWidth: Dp = 2.dp,
): Modifier = composed {
    val config = LocalGlassConfig.current
    val shouldAnimate = animate && config.animationsEnabled

    val phase = if (shouldAnimate) {
        val transition = rememberInfiniteTransition(label = "geminiBorderPhase")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 7.142857f, // Seamless loop multiple for 0.14 angular speed
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "geminiTime",
        )
        value
    } else {
        0.4f
    }

    val focusBoost by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 380f),
        label = "geminiFocusBoost",
    )

    val runtimeShader = remember {
        runCatching { RuntimeShader(LiquidGlassShaders.GEMINI_BORDER_AGSL) }.getOrNull()
    }

    val geminiSapphire = Color(0xFF4285F4)
    val geminiPeriwinkle = Color(0xFF6E8BFF)
    val geminiViolet = Color(0xFF9B72CB)
    val geminiRose = Color(0xFFE06C88)

    this.drawWithCache {
        val radiusPx = cornerRadius.toPx()
        val strokePx = strokeWidth.toPx()
        val fallbackBrush = Brush.linearGradient(
            colors = listOf(geminiSapphire, geminiPeriwinkle, geminiViolet, geminiRose),
            start = Offset.Zero,
            end = Offset(size.width, size.height),
        )
        onDrawWithContent {
            drawContent()
            if (runtimeShader != null) {
                runtimeShader.setFloatUniform("iResolution", size.width, size.height)
                runtimeShader.setFloatUniform("iCornerRadius", radiusPx)
                runtimeShader.setFloatUniform("iTime", phase)
                runtimeShader.setFloatUniform("iFocusBoost", focusBoost)
                runtimeShader.setFloatUniform("iStrokeWidth", strokePx)
                runtimeShader.setColorUniform("iAccentA", geminiSapphire.toArgb())
                runtimeShader.setColorUniform("iAccentB", geminiPeriwinkle.toArgb())
                runtimeShader.setColorUniform("iAccentC", geminiViolet.toArgb())
                runtimeShader.setColorUniform("iAccentD", geminiRose.toArgb())
                drawRoundRect(
                    brush = ShaderBrush(runtimeShader),
                    cornerRadius = CornerRadius(radiusPx, radiusPx),
                )
            } else {
                drawRoundRect(
                    brush = fallbackBrush,
                    cornerRadius = CornerRadius(radiusPx, radiusPx),
                    alpha = 0.42f + 0.45f * focusBoost,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokePx),
                )
            }
        }
    }
}

/**
 * Hardware-accelerated RenderEffect blur applied to underlying workspace layers when
 * floating frosted overlays (folders, context menus, search) are open.
 */
fun Modifier.workspaceBackdropBlur(blurRadius: Dp): Modifier = this.graphicsLayer {
    val radiusPx = blurRadius.toPx()
    renderEffect = if (radiusPx > 0.5f) {
        RenderEffect.createBlurEffect(radiusPx, radiusPx, Shader.TileMode.CLAMP)
            .asComposeRenderEffect()
    } else {
        null
    }
}

/**
 * Material 3 Expressive tactile press scale spring modifier.
 */
fun Modifier.expressivePressScale(pressed: Boolean, targetScale: Float = 0.92f): Modifier = composed {
    val scale by animateFloatAsState(
        targetValue = if (pressed) targetScale else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 520f),
        label = "expressivePressScale",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
