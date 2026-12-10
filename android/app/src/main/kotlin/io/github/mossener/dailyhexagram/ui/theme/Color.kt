package io.github.mossener.dailyhexagram.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

object XuanPaperPalette {
    val Paper = Color(0xFFF7F5EE)
    val Surface = Color(0xFFFFFEF9)
    val HeaderSurface = Color(0xFFFCFBF5)
    val Ink = Color(0xFF23372F)
    val Slate = Color(0xFF526158)
    val Muted = Color(0xFF62685E)
    val Line = Color(0xFFD8D9CC)
    val Pine = Color(0xFF203D34)
    val LightPine = Color(0xFFE9EEE5)
    val Seal = Color(0xFF9B442E)
    val SealDark = Color(0xFF763321)
    val OnSeal = Color(0xFFFFFAF1)
    val Sand = Color(0xFFF0E9D8)

    val NavActiveBg = Color(0xFFEDF1E6)
    val NavActiveInk = Color(0xFF294736)

    val HeroText = Color(0xFFFFF9E8)
    val HeroMeta = Color(0xFFD8E1CF)
    val HeroStateBorder = Color(0x66C9D3AD)
    val HeroStateDot = Color(0xFFEDC782)
    val HeroTrigrams = Color(0xFFD9E3D1)
    val HeroYaoLink = Color(0xFFF4E5C3)
    val HeroSummaryTitle = Color(0xFFEDDAAC)
    val HeroSummaryBody = Color(0xFFF3F2E4)
    val HeroSummaryDivider = Color(0x40D2D9BD)
    val HeroContour = Color(0xFFAFBD9C)

    val FigureBg = Color(0xFFF1EEDF)
    val FigureBorder = Color(0xFFD8DBC6)
    val FigureTitle = Color(0xFF334838)
    val FigureCaption = Color(0xFF4E5B4E)
    val FigureInkLine = Color(0xFF324638)
    val FigureLineName = Color(0xFF586153)
    val FigurePressedBg = Color(0xFFE3DDC6)

    val SourceBannerBg = Color(0xFFEEF0E6)
    val SourceBannerBorder = Color(0xFFD8DFD0)
    val SourceBannerText = Color(0xFF344C3E)

    val TabTrackBg = Color(0xFFF0F0E7)
    val TabSelectedBorder = Color(0xFFDCDCCA)
    val SubtleDivider = Color(0xFFE3E4D9)
    val DashedDivider = Color(0xFFD8DBCA)
    val SearchBorder = Color(0xFFB6C0AE)

    val TagGoodBg = Color(0xFFE1ECDF)
    val TagGoodText = Color(0xFF375A3F)
    val TagSmallBg = Color(0xFFF5EAD2)
    val TagSmallText = Color(0xFF735118)
    val TagBadBg = Color(0xFFF5E1DA)
    val TagBadText = Color(0xFF8A3F31)
    val TagNeutralBg = Color(0xFFECEEE7)
    val TagNeutralText = Color(0xFF465348)

    val BrandSealBg = Seal
    val BrandSealBar = Color(0xFFFFF8E8)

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

@Immutable
data class XuanPaperColors(
    val isDark: Boolean = false,
    val paper: Color = XuanPaperPalette.Paper,
    val surface: Color = XuanPaperPalette.Surface,
    val headerSurface: Color = XuanPaperPalette.HeaderSurface,
    val ink: Color = XuanPaperPalette.Ink,
    val slate: Color = XuanPaperPalette.Slate,
    val muted: Color = XuanPaperPalette.Muted,
    val line: Color = XuanPaperPalette.Line,
    val pine: Color = XuanPaperPalette.Pine,
    val lightPine: Color = XuanPaperPalette.LightPine,
    val seal: Color = XuanPaperPalette.Seal,
    val sealDark: Color = XuanPaperPalette.SealDark,
    val onSeal: Color = XuanPaperPalette.OnSeal,
    val sand: Color = XuanPaperPalette.Sand,
    val navActiveBg: Color = XuanPaperPalette.NavActiveBg,
    val navActiveInk: Color = XuanPaperPalette.NavActiveInk,
    val heroText: Color = XuanPaperPalette.HeroText,
    val heroMeta: Color = XuanPaperPalette.HeroMeta,
    val heroStateBorder: Color = XuanPaperPalette.HeroStateBorder,
    val heroStateDot: Color = XuanPaperPalette.HeroStateDot,
    val heroTrigrams: Color = XuanPaperPalette.HeroTrigrams,
    val heroYaoLink: Color = XuanPaperPalette.HeroYaoLink,
    val heroSummaryTitle: Color = XuanPaperPalette.HeroSummaryTitle,
    val heroSummaryBody: Color = XuanPaperPalette.HeroSummaryBody,
    val heroSummaryDivider: Color = XuanPaperPalette.HeroSummaryDivider,
    val heroContour: Color = XuanPaperPalette.HeroContour,
    val figureBg: Color = XuanPaperPalette.FigureBg,
    val figureBorder: Color = XuanPaperPalette.FigureBorder,
    val figureTitle: Color = XuanPaperPalette.FigureTitle,
    val figureCaption: Color = XuanPaperPalette.FigureCaption,
    val figureInkLine: Color = XuanPaperPalette.FigureInkLine,
    val figureLineName: Color = XuanPaperPalette.FigureLineName,
    val figurePressedBg: Color = XuanPaperPalette.FigurePressedBg,
    val sourceBannerBg: Color = XuanPaperPalette.SourceBannerBg,
    val sourceBannerBorder: Color = XuanPaperPalette.SourceBannerBorder,
    val sourceBannerText: Color = XuanPaperPalette.SourceBannerText,
    val tabTrackBg: Color = XuanPaperPalette.TabTrackBg,
    val tabSelectedBorder: Color = XuanPaperPalette.TabSelectedBorder,
    val subtleDivider: Color = XuanPaperPalette.SubtleDivider,
    val dashedDivider: Color = XuanPaperPalette.DashedDivider,
    val searchBorder: Color = XuanPaperPalette.SearchBorder,
    val tagGoodBg: Color = XuanPaperPalette.TagGoodBg,
    val tagGoodText: Color = XuanPaperPalette.TagGoodText,
    val tagSmallBg: Color = XuanPaperPalette.TagSmallBg,
    val tagSmallText: Color = XuanPaperPalette.TagSmallText,
    val tagBadBg: Color = XuanPaperPalette.TagBadBg,
    val tagBadText: Color = XuanPaperPalette.TagBadText,
    val tagNeutralBg: Color = XuanPaperPalette.TagNeutralBg,
    val tagNeutralText: Color = XuanPaperPalette.TagNeutralText,
    val brandSealBg: Color = XuanPaperPalette.BrandSealBg,
    val brandSealBar: Color = XuanPaperPalette.BrandSealBar,
    val dayDefaultBg: Color = XuanPaperPalette.DayDefaultBg,
    val daySelectedBg: Color = XuanPaperPalette.DaySelectedBg,
    val dayFutureBg: Color = XuanPaperPalette.DayFutureBg,
    val dayFutureText: Color = XuanPaperPalette.DayFutureText,
    val recordBoxBg: Color = XuanPaperPalette.RecordBoxBg,
    val chipBg: Color = XuanPaperPalette.ChipBg,
    val chipSelectedBg: Color = XuanPaperPalette.ChipSelectedBg,
    val chipSelectedBorder: Color = XuanPaperPalette.ChipSelectedBorder,
    val chipSelectedText: Color = XuanPaperPalette.ChipSelectedText,
)

val LocalXuanColors = staticCompositionLocalOf { XuanPaperColors() }
