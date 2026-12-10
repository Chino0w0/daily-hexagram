package io.github.mossener.dailyhexagram.ui.calendar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import io.github.mossener.dailyhexagram.ui.theme.XuanColors

/**
 * Calendar-specific theme-aware color accessors backed by [XuanColors].
 */
internal object CalendarPalette {
    val Paper: Color
        @Composable @ReadOnlyComposable get() = XuanColors.paper
    val Surface: Color
        @Composable @ReadOnlyComposable get() = XuanColors.surface
    val Ink: Color
        @Composable @ReadOnlyComposable get() = XuanColors.ink
    val Slate: Color
        @Composable @ReadOnlyComposable get() = XuanColors.slate
    val Muted: Color
        @Composable @ReadOnlyComposable get() = XuanColors.muted
    val Line: Color
        @Composable @ReadOnlyComposable get() = XuanColors.line
    val Seal: Color
        @Composable @ReadOnlyComposable get() = XuanColors.seal
    val OnSeal: Color
        @Composable @ReadOnlyComposable get() = XuanColors.onSeal

    val DayDefaultBg: Color
        @Composable @ReadOnlyComposable get() = XuanColors.dayDefaultBg
    val DaySelectedBg: Color
        @Composable @ReadOnlyComposable get() = XuanColors.daySelectedBg
    val DayFutureBg: Color
        @Composable @ReadOnlyComposable get() = XuanColors.dayFutureBg
    val DayFutureText: Color
        @Composable @ReadOnlyComposable get() = XuanColors.dayFutureText
    val RecordBoxBg: Color
        @Composable @ReadOnlyComposable get() = XuanColors.recordBoxBg
    val ChipBg: Color
        @Composable @ReadOnlyComposable get() = XuanColors.chipBg
    val ChipSelectedBg: Color
        @Composable @ReadOnlyComposable get() = XuanColors.chipSelectedBg
    val ChipSelectedBorder: Color
        @Composable @ReadOnlyComposable get() = XuanColors.chipSelectedBorder
    val ChipSelectedText: Color
        @Composable @ReadOnlyComposable get() = XuanColors.chipSelectedText
}
