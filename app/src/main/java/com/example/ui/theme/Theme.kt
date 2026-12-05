package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = TwinCyan,
    onPrimary = Color(0xFF002430),
    primaryContainer = TwinCyanContainerDark,
    onPrimaryContainer = Color(0xFFB3EEFF),
    secondary = TwinIndigo,
    onSecondary = Color.White,
    secondaryContainer = TwinIndigoContainerDark,
    onSecondaryContainer = Color(0xFFD6DAFF),
    tertiary = TwinEmerald,
    onTertiary = Color(0xFF00291B),
    tertiaryContainer = TwinEmeraldContainerDark,
    onTertiaryContainer = Color(0xFFA7F3D0),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceVariant,
    surfaceContainerHigh = DarkSurfaceElevated,
    outline = DarkOutline,
    error = TwinErrorDark,
    onError = Color(0xFF3D0000)
)

private val LightColorScheme = lightColorScheme(
    primary = TwinCyanDark,
    onPrimary = Color.White,
    primaryContainer = TwinCyanContainerLight,
    onPrimaryContainer = Color(0xFF002938),
    secondary = TwinIndigoLight,
    onSecondary = Color.White,
    secondaryContainer = TwinIndigoContainerLight,
    onSecondaryContainer = Color(0xFF1E1B4B),
    tertiary = Color(0xFF059669),
    onTertiary = Color.White,
    tertiaryContainer = TwinEmeraldContainerLight,
    onTertiaryContainer = Color(0xFF064E3B),
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLow = LightSurface,
    surfaceContainer = LightSurfaceVariant,
    surfaceContainerHigh = Color(0xFFE2E8F0),
    outline = LightOutline,
    error = TwinErrorLight,
    onError = Color.White
)

val TwinShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TwinSpaceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = TwinShapes,
        content = content
    )
}
