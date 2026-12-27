package com.pixelglass.launcher.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.pixelglass.launcher.data.model.AccentHueOverride
import com.pixelglass.launcher.data.model.GlassIntensity

@Immutable
data class GlassConfig(
    val intensity: GlassIntensity = GlassIntensity.BALANCED,
    val isDark: Boolean = true,
    val supportsCrossWindowBlur: Boolean = false,
    val animationsEnabled: Boolean = true,
)

val LocalGlassConfig = staticCompositionLocalOf { GlassConfig() }

val PixelGlassShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

val PixelGlassTypography = Typography()

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PixelGlassTheme(
    darkTheme: Boolean = true,
    accentHueOverride: AccentHueOverride = AccentHueOverride.SYSTEM_DYNAMIC,
    glassIntensity: GlassIntensity = GlassIntensity.BALANCED,
    supportsCrossWindowBlur: Boolean = false,
    animationsEnabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = resolveColorScheme(
        context = context,
        darkTheme = darkTheme,
        accentHueOverride = accentHueOverride,
    )

    CompositionLocalProvider(
        LocalGlassConfig provides GlassConfig(
            intensity = glassIntensity,
            isDark = darkTheme,
            supportsCrossWindowBlur = supportsCrossWindowBlur,
            animationsEnabled = animationsEnabled,
        ),
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            shapes = PixelGlassShapes,
            typography = PixelGlassTypography,
            content = content,
        )
    }
}

private fun resolveColorScheme(
    context: android.content.Context,
    darkTheme: Boolean,
    accentHueOverride: AccentHueOverride,
): ColorScheme {
    if (accentHueOverride == AccentHueOverride.SYSTEM_DYNAMIC) {
        return if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }
    val seed = Color(accentHueOverride.seedColorArgb)
    return if (darkTheme) expressiveDarkFromSeed(seed) else expressiveLightFromSeed(seed)
}

private fun expressiveDarkFromSeed(seed: Color): ColorScheme {
    val primary = lerp(seed, Color.White, 0.28f)
    val primaryContainer = lerp(seed, Color(0xFF10131A), 0.62f)
    val onPrimaryContainer = lerp(seed, Color.White, 0.78f)
    val secondary = lerp(seed, Color(0xFFB5C4DF), 0.45f)
    val secondaryContainer = lerp(seed, Color(0xFF171A24), 0.68f)
    val onSecondaryContainer = lerp(secondary, Color.White, 0.72f)
    val tertiary = lerp(seed, Color(0xFFD7B7F3), 0.45f)
    val tertiaryContainer = lerp(seed, Color(0xFF1D1528), 0.65f)
    val onTertiaryContainer = lerp(tertiary, Color.White, 0.75f)
    return darkColorScheme(
        primary = primary,
        onPrimary = lerp(seed, Color.Black, 0.72f),
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = Color(0xFF141923),
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = Color(0xFF21142E),
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        surface = Color(0xFF111319),
        surfaceContainerLowest = Color(0xFF0C0E13),
        surfaceContainerLow = Color(0xFF171A22),
        surfaceContainer = Color(0xFF1C2029),
        surfaceContainerHigh = Color(0xFF252A35),
        surfaceContainerHighest = Color(0xFF303644),
        onSurface = Color(0xFFE7EBF3),
        onSurfaceVariant = Color(0xFFB6BECE),
        outline = Color(0xFF6B7487),
        outlineVariant = Color(0xFF383F50),
    )
}

private fun expressiveLightFromSeed(seed: Color): ColorScheme {
    val primary = lerp(seed, Color.Black, 0.14f)
    val primaryContainer = lerp(seed, Color.White, 0.78f)
    val onPrimaryContainer = lerp(seed, Color.Black, 0.56f)
    val secondary = lerp(seed, Color(0xFF536078), 0.42f)
    val secondaryContainer = lerp(secondary, Color.White, 0.80f)
    val onSecondaryContainer = lerp(secondary, Color.Black, 0.54f)
    val tertiary = lerp(seed, Color(0xFF7B57A8), 0.42f)
    val tertiaryContainer = lerp(tertiary, Color.White, 0.78f)
    val onTertiaryContainer = lerp(tertiary, Color.Black, 0.55f)
    return lightColorScheme(
        primary = primary,
        onPrimary = Color.White,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = Color.White,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = Color.White,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        surface = Color(0xFFF6F8FC),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFEFF2F8),
        surfaceContainer = Color(0xFFE8ECF5),
        surfaceContainerHigh = Color(0xFFE0E5F0),
        surfaceContainerHighest = Color(0xFFD6DCE9),
        onSurface = Color(0xFF171C26),
        onSurfaceVariant = Color(0xFF475062),
        outline = Color(0xFF778196),
        outlineVariant = Color(0xFFC4CCE0),
    )
}
