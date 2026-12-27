package com.pedro.cinelive.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = NeoColors.Accent,
    onPrimary = NeoColors.OnAccent,
    primaryContainer = NeoColors.SurfaceElevated,
    onPrimaryContainer = NeoColors.TextPrimary,
    secondary = NeoColors.FocusRing,
    onSecondary = NeoColors.OnFocus,
    background = NeoColors.Bg,
    onBackground = NeoColors.TextPrimary,
    surface = NeoColors.Surface,
    onSurface = NeoColors.TextPrimary,
    error = NeoColors.Red,
    onError = NeoColors.TextPrimary
)

@Composable
fun CineLiveTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        content = content
    )
}
