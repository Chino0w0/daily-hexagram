package io.github.mossener.dailyhexagram.ui.theme

import android.app.Activity
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import io.github.mossener.dailyhexagram.data.preferences.ThemeMode

private val XuanLightColorScheme = lightColorScheme(
    primary = XuanPaperPalette.Seal,
    onPrimary = XuanPaperPalette.OnSeal,
    primaryContainer = XuanPaperPalette.Sand,
    onPrimaryContainer = XuanPaperPalette.SealDark,
    secondary = XuanPaperPalette.Pine,
    onSecondary = XuanPaperPalette.HeroText,
    secondaryContainer = XuanPaperPalette.LightPine,
    onSecondaryContainer = XuanPaperPalette.Ink,
    tertiary = XuanPaperPalette.Slate,
    onTertiary = Color.White,
    background = XuanPaperPalette.Paper,
    onBackground = XuanPaperPalette.Ink,
    surface = XuanPaperPalette.Surface,
    onSurface = XuanPaperPalette.Ink,
    surfaceVariant = XuanPaperPalette.Sand,
    onSurfaceVariant = XuanPaperPalette.Slate,
    outline = XuanPaperPalette.Line,
    outlineVariant = XuanPaperPalette.SubtleDivider,
)

private val XuanDarkColorScheme = darkColorScheme(
    primary = NightInkPalette.Seal,
    onPrimary = NightInkPalette.OnSeal,
    primaryContainer = NightInkPalette.Sand,
    onPrimaryContainer = NightInkPalette.Ink,
    secondary = NightInkPalette.Pine,
    onSecondary = NightInkPalette.HeroText,
    secondaryContainer = NightInkPalette.LightPine,
    onSecondaryContainer = NightInkPalette.Ink,
    tertiary = NightInkPalette.Slate,
    onTertiary = NightInkPalette.Paper,
    background = NightInkPalette.Paper,
    onBackground = NightInkPalette.Ink,
    surface = NightInkPalette.Surface,
    onSurface = NightInkPalette.Ink,
    surfaceVariant = NightInkPalette.Sand,
    onSurfaceVariant = NightInkPalette.Slate,
    outline = NightInkPalette.Line,
    outlineVariant = NightInkPalette.SubtleDivider,
)

/**
 * Current theme-aware Xuan Paper / Night Ink color tokens.
 */
val XuanColors: XuanPaperColors
    @Composable
    @ReadOnlyComposable
    get() = LocalXuanColors.current

/**
 * Resolves whether dark mode is active for a given [ThemeMode].
 */
@Composable
fun resolveDarkTheme(themeMode: ThemeMode): Boolean = when (themeMode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

/**
 * Edge-to-edge system bar scrim colors matching the active Xuan/Night Ink header surface.
 */
data class XuanSystemBarPalette(
    val statusBarScrim: Int,
    val navigationBarScrim: Int,
    val isDark: Boolean,
)

fun xuanSystemBarPalette(darkTheme: Boolean): XuanSystemBarPalette {
    val barColor = if (darkTheme) NightInkPalette.HeaderSurface else XuanPaperPalette.HeaderSurface
    val argb = barColor.toArgb()
    return XuanSystemBarPalette(
        statusBarScrim = argb,
        navigationBarScrim = argb,
        isDark = darkTheme,
    )
}

/**
 * Configures edge-to-edge status and navigation bar appearance on a [ComponentActivity].
 */
fun ComponentActivity.applyXuanEdgeToEdge(darkTheme: Boolean) {
    val palette = xuanSystemBarPalette(darkTheme)
    val style = if (palette.isDark) {
        SystemBarStyle.dark(palette.statusBarScrim)
    } else {
        SystemBarStyle.light(palette.statusBarScrim, palette.navigationBarScrim)
    }
    enableEdgeToEdge(
        statusBarStyle = style,
        navigationBarStyle = style,
    )
}

/**
 * Updates system bar icon contrast whenever [darkTheme] changes inside Compose.
 */
@Composable
fun XuanSystemBarsEffect(darkTheme: Boolean) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }
}

@Composable
fun XuanPaperTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    darkTheme: Boolean = resolveDarkTheme(themeMode),
    content: @Composable () -> Unit,
) {
    val xuanColors = if (darkTheme) NightInkXuanColors else XuanPaperColors()
    val colorScheme = if (darkTheme) XuanDarkColorScheme else XuanLightColorScheme

    XuanSystemBarsEffect(darkTheme = darkTheme)

    CompositionLocalProvider(LocalXuanColors provides xuanColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = XuanPaperTypography,
            content = content,
        )
    }
}
