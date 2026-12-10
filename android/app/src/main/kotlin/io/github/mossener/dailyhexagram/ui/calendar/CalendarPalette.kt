package io.github.mossener.dailyhexagram.ui.calendar

import androidx.compose.ui.graphics.Color
import io.github.mossener.dailyhexagram.ui.theme.XuanPaperPalette

/**
 * Calendar-specific tints paired with [XuanPaperPalette].
 */
internal object CalendarPalette {
    val Paper = XuanPaperPalette.Paper
    val Surface = XuanPaperPalette.Surface
    val Ink = XuanPaperPalette.Ink
    val Slate = XuanPaperPalette.Slate
    val Muted = XuanPaperPalette.Muted
    val Line = XuanPaperPalette.Line
    val Seal = XuanPaperPalette.Seal

    val DayDefaultBg = Color(0xFFF7F7EF)
    val DaySelectedBg = Color(0xFFF6EBDF)
    val DayFutureBg = Color(0xFFFAFAF4)
    val DayFutureText = Color(0xFF7D8378)
    val RecordBoxBg = Color(0xFFEFF2E8)
    val ChipBg = Color(0xFFFBFBF4)
    val ChipSelectedBg = Color(0xFFE8EEE2)
    val ChipSelectedBorder = Color(0xFF87977E)
    val ChipSelectedText = Color(0xFF294B33)
}
