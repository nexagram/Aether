package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AetherDarkColorScheme = darkColorScheme(
    primary = AetherCyan,
    onPrimary = ObsidianVoid,
    primaryContainer = AetherCyanSoft,
    onPrimaryContainer = AetherCyan,
    secondary = AetherIndigo,
    onSecondary = ObsidianVoid,
    secondaryContainer = AetherIndigoSoft,
    onSecondaryContainer = AetherIndigo,
    tertiary = AetherEmerald,
    onTertiary = ObsidianVoid,
    tertiaryContainer = AetherEmeraldSoft,
    onTertiaryContainer = AetherEmerald,
    background = ObsidianVoid,
    onBackground = InkLight,
    surface = ObsidianSurface,
    onSurface = InkLight,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianCardHigh,
    surfaceContainerHighest = ObsidianOutlineSubtle,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineSubtle,
    error = AetherRose,
    onError = ObsidianVoid,
    errorContainer = AetherRoseSoft,
    onErrorContainer = AetherRose,
)

private val AetherLightColorScheme = lightColorScheme(
    primary = AetherCyanDeep,
    onPrimary = ArcticSurface,
    primaryContainer = ArcticCardHigh,
    onPrimaryContainer = AetherCyanDeep,
    secondary = AetherIndigoDeep,
    onSecondary = ArcticSurface,
    secondaryContainer = ArcticCardHigh,
    onSecondaryContainer = AetherIndigoDeep,
    tertiary = AetherEmeraldSoft,
    onTertiary = ArcticSurface,
    background = ArcticCanvas,
    onBackground = InkDark,
    surface = ArcticSurface,
    onSurface = InkDark,
    surfaceVariant = ArcticCard,
    onSurfaceVariant = InkDarkMuted,
    surfaceContainerLowest = ArcticSurface,
    surfaceContainerLow = ArcticCanvas,
    surfaceContainer = ArcticCard,
    surfaceContainerHigh = ArcticCardHigh,
    surfaceContainerHighest = ArcticOutline,
    outline = ArcticOutline,
    outlineVariant = ArcticCardHigh,
    error = AetherRose,
    onError = ArcticSurface,
)

val AetherShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun AetherTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) AetherDarkColorScheme else AetherLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AetherTypography,
        shapes = AetherShapes,
        content = content,
    )
}
