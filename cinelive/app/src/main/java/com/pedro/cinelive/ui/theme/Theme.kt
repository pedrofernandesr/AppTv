package com.pedro.cinelive.ui.theme

import android.provider.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

val LocalReducedMotion = staticCompositionLocalOf { false }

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
    error = NeoColors.RedBadge,
    onError = Color.White
)

@Composable
fun CineLiveTheme(
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }

    CompositionLocalProvider(LocalReducedMotion provides reducedMotion) {
        MaterialTheme(
            colorScheme = DarkColorScheme,
            content = content
        )
    }
}
