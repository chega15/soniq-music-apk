package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.example.model.CustomAccent
import com.example.model.ThemeMode

val LocalIsDarkTheme = staticCompositionLocalOf { true }

private val SoniqShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

fun buildSoniqColorScheme(
    themeMode: ThemeMode,
    customAccent: CustomAccent,
    customUseDarkBase: Boolean
): Pair<ColorScheme, Boolean> {
    val activeAccent = when (themeMode) {
        ThemeMode.DARK -> CustomAccent.AMBER
        ThemeMode.LIGHT -> CustomAccent.AMBER
        ThemeMode.CUSTOM -> customAccent
    }
    val palette = accentPaletteFor(activeAccent)
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.CUSTOM -> customUseDarkBase
    }

    val colorScheme = if (isDark) {
        val tint = if (themeMode == ThemeMode.CUSTOM) palette.primaryDark else AmberGold
        val bg = if (themeMode == ThemeMode.CUSTOM) lerp(ObsidianBg, tint, 0.06f) else ObsidianBg
        val surface = if (themeMode == ThemeMode.CUSTOM) lerp(ObsidianSurface, tint, 0.08f) else ObsidianSurface
        val surfaceHigh = if (themeMode == ThemeMode.CUSTOM) lerp(ObsidianSurfaceHigh, tint, 0.11f) else ObsidianSurfaceHigh
        darkColorScheme(
            primary = palette.primaryDark,
            onPrimary = palette.onPrimaryDark,
            primaryContainer = palette.containerDark,
            onPrimaryContainer = palette.primaryDark,
            secondary = lerp(palette.primaryDark, Color.White, 0.25f),
            onSecondary = palette.onPrimaryDark,
            secondaryContainer = surfaceHigh,
            onSecondaryContainer = IvoryText,
            background = bg,
            onBackground = IvoryText,
            surface = surface,
            onSurface = IvoryText,
            surfaceVariant = surfaceHigh,
            onSurfaceVariant = MutedSlateText,
            surfaceContainerLowest = bg,
            surfaceContainerLow = surface,
            surfaceContainer = surfaceHigh,
            surfaceContainerHigh = lerp(surfaceHigh, Color.White, 0.05f),
            surfaceContainerHighest = lerp(surfaceHigh, Color.White, 0.1f),
            outline = if (themeMode == ThemeMode.CUSTOM) lerp(ObsidianOutline, tint, 0.25f) else ObsidianOutline,
            outlineVariant = ObsidianOutline.copy(alpha = 0.6f)
        )
    } else {
        val tint = if (themeMode == ThemeMode.CUSTOM) palette.primaryLight else AmberGoldDark
        val bg = if (themeMode == ThemeMode.CUSTOM) lerp(AlabasterBg, tint, 0.05f) else AlabasterBg
        val surface = AlabasterSurface
        val surfaceHigh = if (themeMode == ThemeMode.CUSTOM) lerp(AlabasterSurfaceHigh, tint, 0.08f) else AlabasterSurfaceHigh
        lightColorScheme(
            primary = palette.primaryLight,
            onPrimary = palette.onPrimaryLight,
            primaryContainer = palette.containerLight,
            onPrimaryContainer = palette.primaryLight,
            secondary = lerp(palette.primaryLight, InkText, 0.2f),
            onSecondary = Color.White,
            secondaryContainer = surfaceHigh,
            onSecondaryContainer = InkText,
            background = bg,
            onBackground = InkText,
            surface = surface,
            onSurface = InkText,
            surfaceVariant = surfaceHigh,
            onSurfaceVariant = WarmGrayText,
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = bg,
            surfaceContainer = surfaceHigh,
            surfaceContainerHigh = lerp(surfaceHigh, InkText, 0.04f),
            surfaceContainerHighest = lerp(surfaceHigh, InkText, 0.08f),
            outline = if (themeMode == ThemeMode.CUSTOM) lerp(AlabasterOutline, tint, 0.25f) else AlabasterOutline,
            outlineVariant = AlabasterOutline.copy(alpha = 0.7f)
        )
    }

    return colorScheme to isDark
}

@Composable
fun SoniqTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    customAccent: CustomAccent = CustomAccent.AMBER,
    customUseDarkBase: Boolean = true,
    content: @Composable () -> Unit
) {
    val (colorScheme, isDark) = buildSoniqColorScheme(themeMode, customAccent, customUseDarkBase)
    CompositionLocalProvider(LocalIsDarkTheme provides isDark) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SoniqTypography,
            shapes = SoniqShapes,
            content = content
        )
    }
}
