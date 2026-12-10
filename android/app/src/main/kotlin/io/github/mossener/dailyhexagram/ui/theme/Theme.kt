package io.github.mossener.dailyhexagram.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private val XuanLightColorScheme = lightColorScheme(
    primary = XuanPaperPalette.Seal,
    onPrimary = Color(0xFFFFFAF1),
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

@Composable
fun XuanPaperTheme(
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalXuanColors provides XuanPaperColors()) {
        MaterialTheme(
            colorScheme = XuanLightColorScheme,
            typography = XuanPaperTypography,
            content = content,
        )
    }
}
