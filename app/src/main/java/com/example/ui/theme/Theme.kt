package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class AtlasExtendedColors(
    val protectedGreen: Color,
    val protectedContainer: Color,
    val connectingCyan: Color,
    val connectingContainer: Color,
    val warningAmber: Color,
    val warningContainer: Color,
    val blockedRed: Color,
    val blockedContainer: Color,
    val cardBorder: Color,
    val elevatedSurface: Color,
    val isDark: Boolean,
)

val LocalAtlasColors = staticCompositionLocalOf {
    AtlasExtendedColors(
        protectedGreen = EmeraldPrimary,
        protectedContainer = EmeraldContainer,
        connectingCyan = CyanAccent,
        connectingContainer = CyanContainer,
        warningAmber = AmberAccent,
        warningContainer = AmberContainer,
        blockedRed = CrimsonAccent,
        blockedContainer = CrimsonContainer,
        cardBorder = ObsidianBorder,
        elevatedSurface = ObsidianSurfaceHigh,
        isDark = true,
    )
}

private val AtlasDarkColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldOnContainer,
    secondary = CyanAccent,
    onSecondary = Color(0xFF032030),
    secondaryContainer = CyanContainer,
    onSecondaryContainer = CyanOnContainer,
    tertiary = AmberAccent,
    onTertiary = Color(0xFF2B1C00),
    background = ObsidianBg,
    onBackground = ObsidianTextPrimary,
    surface = ObsidianSurface,
    onSurface = ObsidianTextPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = ObsidianTextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    outline = ObsidianBorder,
    outlineVariant = Color(0xFF1A2838),
    error = CrimsonAccent,
    errorContainer = CrimsonContainer,
)

private val AtlasLightColorScheme = lightColorScheme(
    primary = LightEmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = LightEmeraldContainer,
    onPrimaryContainer = LightEmeraldOnContainer,
    secondary = LightCyanAccent,
    onSecondary = Color.White,
    secondaryContainer = LightCyanContainer,
    onSecondaryContainer = Color(0xFF002F4A),
    tertiary = LightAmberAccent,
    onTertiary = Color.White,
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceHigh,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = LightSurfaceHigh,
    surfaceContainerHigh = LightSurfaceHighest,
    outline = LightBorder,
    outlineVariant = Color(0xFFE0E8F2),
    error = LightCrimsonAccent,
    errorContainer = Color(0xFFFFE4E7),
)

private val AtlasShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun AtlasShieldTheme(
    themeMode: String = "DARK",
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        "LIGHT" -> false
        "SYSTEM" -> isSystemInDarkTheme()
        else -> true
    }

    val colorScheme = if (isDark) AtlasDarkColorScheme else AtlasLightColorScheme
    val extendedColors = if (isDark) {
        AtlasExtendedColors(
            protectedGreen = EmeraldPrimary,
            protectedContainer = EmeraldContainer,
            connectingCyan = CyanAccent,
            connectingContainer = CyanContainer,
            warningAmber = AmberAccent,
            warningContainer = AmberContainer,
            blockedRed = CrimsonAccent,
            blockedContainer = CrimsonContainer,
            cardBorder = ObsidianBorder,
            elevatedSurface = ObsidianSurfaceHigh,
            isDark = true,
        )
    } else {
        AtlasExtendedColors(
            protectedGreen = LightEmeraldPrimary,
            protectedContainer = LightEmeraldContainer,
            connectingCyan = LightCyanAccent,
            connectingContainer = LightCyanContainer,
            warningAmber = LightAmberAccent,
            warningContainer = Color(0xFFFFF3DC),
            blockedRed = LightCrimsonAccent,
            blockedContainer = Color(0xFFFFE4E7),
            cardBorder = LightBorder,
            elevatedSurface = LightSurface,
            isDark = false,
        )
    }

    CompositionLocalProvider(LocalAtlasColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AtlasTypography,
            shapes = AtlasShapes,
            content = content,
        )
    }
}

object AtlasTheme {
    val colors: AtlasExtendedColors
        @Composable get() = LocalAtlasColors.current
}
