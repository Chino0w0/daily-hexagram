package io.github.mossener.dailyhexagram.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mossener.dailyhexagram.core.CalendarGrade
import io.github.mossener.dailyhexagram.core.HeluoGrade
import io.github.mossener.dailyhexagram.core.PersonalGrade
import io.github.mossener.dailyhexagram.ui.theme.XuanColors
import io.github.mossener.dailyhexagram.ui.theme.XuanPaperPalette

enum class GradeTagTone(val background: Color, val foreground: Color) {
    GOOD(XuanPaperPalette.TagGoodBg, XuanPaperPalette.TagGoodText),
    SMALL_GOOD(XuanPaperPalette.TagSmallBg, XuanPaperPalette.TagSmallText),
    BAD(XuanPaperPalette.TagBadBg, XuanPaperPalette.TagBadText),
    NEUTRAL(XuanPaperPalette.TagNeutralBg, XuanPaperPalette.TagNeutralText),
}

@Composable
@ReadOnlyComposable
fun GradeTagTone.themedColors(): Pair<Color, Color> {
    val colors = XuanColors
    return when (this) {
        GradeTagTone.GOOD -> colors.tagGoodBg to colors.tagGoodText
        GradeTagTone.SMALL_GOOD -> colors.tagSmallBg to colors.tagSmallText
        GradeTagTone.BAD -> colors.tagBadBg to colors.tagBadText
        GradeTagTone.NEUTRAL -> colors.tagNeutralBg to colors.tagNeutralText
    }
}

fun HeluoGrade.toTagTone(): GradeTagTone = when (this) {
    HeluoGrade.GOOD -> GradeTagTone.GOOD
    HeluoGrade.SMALL_GOOD -> GradeTagTone.SMALL_GOOD
    HeluoGrade.SMALL_BAD, HeluoGrade.BAD -> GradeTagTone.BAD
}

fun CalendarGrade.toTagTone(): GradeTagTone = when (this) {
    CalendarGrade.GOOD -> GradeTagTone.GOOD
    CalendarGrade.SMALL_GOOD -> GradeTagTone.SMALL_GOOD
    CalendarGrade.BAD -> GradeTagTone.BAD
}

fun PersonalGrade.toTagTone(): GradeTagTone = when (this) {
    PersonalGrade.GOOD -> GradeTagTone.GOOD
    PersonalGrade.SMALL_GOOD -> GradeTagTone.SMALL_GOOD
    PersonalGrade.BAD -> GradeTagTone.BAD
    PersonalGrade.NEUTRAL, PersonalGrade.UNRATED -> GradeTagTone.NEUTRAL
}

fun gradeTagToneForLabel(label: String): GradeTagTone = when {
    label.contains("凶") -> GradeTagTone.BAD
    label.contains("小吉") -> GradeTagTone.SMALL_GOOD
    label.contains("吉") -> GradeTagTone.GOOD
    else -> GradeTagTone.NEUTRAL
}

@Composable
fun GradeTag(
    grade: HeluoGrade,
    modifier: Modifier = Modifier,
) {
    GradeTag(text = grade.label, tone = grade.toTagTone(), modifier = modifier)
}

@Composable
fun GradeTag(
    grade: CalendarGrade,
    modifier: Modifier = Modifier,
) {
    GradeTag(text = grade.label, tone = grade.toTagTone(), modifier = modifier)
}

/**
 * Displays a grade badge where text is ALWAYS shown alongside semantic color.
 */
@Composable
fun GradeTag(
    text: String,
    tone: GradeTagTone = gradeTagToneForLabel(text),
    modifier: Modifier = Modifier,
) {
    val (bgColor, fgColor) = tone.themedColors()
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(bgColor)
            .padding(horizontal = 7.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            color = fgColor,
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
