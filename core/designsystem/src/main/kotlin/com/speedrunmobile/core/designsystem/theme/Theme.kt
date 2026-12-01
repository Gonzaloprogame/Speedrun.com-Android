package com.speedrunmobile.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColors = darkColorScheme(
    primary = Violet80,
    onPrimary = Violet20,
    primaryContainer = Color(0xFF3B2AA8),
    onPrimaryContainer = Violet90,
    secondary = Teal80,
    onSecondary = Ink0,
    secondaryContainer = Color(0xFF00463B),
    onSecondaryContainer = Teal90,
    tertiary = Amber80,
    onTertiary = Ink0,
    error = Red80,
    background = Ink5,
    onBackground = Ink90,
    surface = Ink5,
    onSurface = Ink90,
    surfaceVariant = Ink20,
    onSurfaceVariant = Ink60,
    surfaceContainerLowest = Ink0,
    surfaceContainerLow = Ink10,
    surfaceContainer = Ink15,
    surfaceContainerHigh = Ink20,
    surfaceContainerHighest = Ink30,
    outline = Color(0xFF3A4152),
    outlineVariant = Ink20,
)

private val LightColors = lightColorScheme(
    primary = Violet40,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Violet90,
    onPrimaryContainer = Violet20,
    secondary = Teal40,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Teal90,
    onSecondaryContainer = Color(0xFF00201A),
    tertiary = Amber40,
    error = Red40,
    background = Paper,
    onBackground = Ink10,
    surface = Paper,
    onSurface = Ink10,
    surfaceVariant = Paper2,
    onSurfaceVariant = Color(0xFF555C6E),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF9F9FD),
    surfaceContainer = Color(0xFFF1F2F8),
    surfaceContainerHigh = Paper2,
    surfaceContainerHighest = Color(0xFFE3E5EE),
    outline = Color(0xFFB9BECC),
    outlineVariant = Color(0xFFDDE0EA),
)


val SpeedrunShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

/**
 * Speedrun Mobile theme. Material 3 is the foundation, but colors, shapes, typography and the
 * extra [SpeedrunColors] are our own. Dynamic color is intentionally disabled to keep the brand.
 */
@Composable
fun SpeedrunTheme(darkTheme: Boolean = true, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalSpeedrunColors provides if (darkTheme) DarkSpeedrunColors else LightSpeedrunColors) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = SpeedrunTypography,
            shapes = SpeedrunShapes,
            content = content,
        )
    }
}

object SpeedrunTheme {
    val colors: SpeedrunColors
        @Composable @ReadOnlyComposable get() = LocalSpeedrunColors.current
}

object Spacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}
