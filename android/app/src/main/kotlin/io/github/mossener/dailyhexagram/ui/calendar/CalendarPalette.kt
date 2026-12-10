package io.github.mossener.dailyhexagram.ui.calendar

import androidx.compose.ui.graphics.Color
import io.github.mossener.dailyhexagram.core.CalendarGrade

/**
 * Prototype Xuan-paper palette used by Calendar & Journal components in Wave 2a.
 * Aligned 1:1 with `src/page.html` CSS tokens (`XuanPaperTheme` in P2).
 */
internal object CalendarPalette {
    val Paper = Color(0xFFF7F5EE)
    val Surface = Color(0xFFFFFEF9)
    val Ink = Color(0xFF23372F)
    val Slate = Color(0xFF526158)
    val Muted = Color(0xFF62685E)
    val Line = Color(0xFFD8D9CC)
    val Pine = Color(0xFF203D34)
    val LightPine = Color(0xFFE9EEE5)
    val Seal = Color(0xFF9B442E)
    val SealDark = Color(0xFF763321)
    val Sand = Color(0xFFF0E9D8)

    val DayDefaultBg = Color(0xFFF7F7EF)
    val DaySelectedBg = Color(0xFFF6EBDF)
    val DayFutureBg = Color(0xFFFAFAF4)
    val DayFutureText = Color(0xFF7D8378)
    val RecordBoxBg = Color(0xFFEFF2E8)
    val ChipBg = Color(0xFFFBFBF4)
    val ChipSelectedBg = Color(0xFFE8EEE2)
    val ChipSelectedBorder = Color(0xFF87977E)
    val ChipSelectedText = Color(0xFF294B33)

    val TagNeutralBg = Color(0xFFECEEE7)
    val TagNeutralFg = Color(0xFF465348)
    val TagGoodBg = Color(0xFFE1ECDF)
    val TagGoodFg = Color(0xFF375A3F)
    val TagSmallGoodBg = Color(0xFFF5EAD2)
    val TagSmallGoodFg = Color(0xFF735118)
    val TagBadBg = Color(0xFFF5E1DA)
    val TagBadFg = Color(0xFF8A3F31)

    fun tagColors(grade: CalendarGrade): Pair<Color, Color> = when (grade) {
        CalendarGrade.GOOD -> TagGoodBg to TagGoodFg
        CalendarGrade.SMALL_GOOD -> TagSmallGoodBg to TagSmallGoodFg
        CalendarGrade.BAD -> TagBadBg to TagBadFg
    }
}
