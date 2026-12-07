package com.example.pushupsslayer.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val ArenaDarkColorScheme = darkColorScheme(
    primary = ArenaColors.Primary,
    onPrimary = ArenaColors.TextPrimary,
    secondary = ArenaColors.Secondary,
    onSecondary = ArenaColors.TextPrimary,
    tertiary = ArenaColors.Success,
    background = ArenaColors.Background,
    onBackground = ArenaColors.TextPrimary,
    surface = ArenaColors.Surface,
    onSurface = ArenaColors.TextPrimary,
    surfaceVariant = ArenaColors.Card,
    onSurfaceVariant = ArenaColors.TextSecondary,
    outline = ArenaColors.Border,
    error = ArenaColors.Primary,
)

@Composable
fun PushupsSlayerTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = ArenaDarkColorScheme,
        typography = ArenaTypography,
        content = content,
    )
}
