package io.github.mossener.dailyhexagram.ui.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mossener.dailyhexagram.core.CalendarGrade
import io.github.mossener.dailyhexagram.core.HexagramEngine
import io.github.mossener.dailyhexagram.ui.components.GradeTagTone
import io.github.mossener.dailyhexagram.ui.components.themedColors
import io.github.mossener.dailyhexagram.ui.components.toTagTone
import io.github.mossener.dailyhexagram.ui.navigation.DayRecordSnapshot
import io.github.mossener.dailyhexagram.ui.theme.XuanColors
import java.time.LocalDate
import java.time.YearMonth

private val WEEKDAY_HEADERS = listOf("一", "二", "三", "四", "五", "六", "日")

@Composable
fun CalendarGrid(
    displayedMonth: YearMonth,
    selectedDate: LocalDate,
    today: LocalDate,
    monthEntries: Map<LocalDate, DayRecordSnapshot>,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onJumpToToday: () -> Unit,
    onSelectDay: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = CalendarPalette.Surface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, CalendarPalette.Line),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            val largeFont = LocalDensity.current.fontScale >= 1.35f
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
            ) {
                val stackHeader = largeFont || maxWidth < 290.dp
                val monthTitle: @Composable () -> Unit = {
                    Text(
                        text = "${displayedMonth.year}年${displayedMonth.monthValue}月",
                        color = CalendarPalette.Ink,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        modifier = Modifier.semantics { heading() },
                    )
                }
                val monthControls: @Composable () -> Unit = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MonthStepButton(
                            symbol = "‹",
                            contentDescription = "上个月",
                            onClick = onPreviousMonth,
                        )
                        OutlinedButton(
                            onClick = onJumpToToday,
                            shape = RoundedCornerShape(5.dp),
                            border = BorderStroke(1.dp, CalendarPalette.Line),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = CalendarPalette.Surface,
                                contentColor = CalendarPalette.Ink,
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .widthIn(min = 48.dp),
                        ) {
                            Text(
                                text = "今天",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        MonthStepButton(
                            symbol = "›",
                            contentDescription = "下个月",
                            onClick = onNextMonth,
                        )
                    }
                }
                if (stackHeader) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        monthTitle()
                        monthControls()
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        monthTitle()
                        monthControls()
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                WEEKDAY_HEADERS.forEach { dayName ->
                    Text(
                        text = dayName,
                        modifier = Modifier
                            .weight(1f)
                            .semantics { contentDescription = "星期$dayName" },
                        textAlign = TextAlign.Center,
                        color = CalendarPalette.Muted,
                        fontSize = 12.sp,
                    )
                }
            }

            val firstDay = displayedMonth.atDay(1)
            val leadingBlanks = firstDay.dayOfWeek.value - 1
            val daysInMonth = displayedMonth.lengthOfMonth()
            val totalCells = leadingBlanks + daysInMonth
            val rows = (totalCells + 6) / 7

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (rowIndex in 0 until rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        for (colIndex in 0 until 7) {
                            val cellIndex = rowIndex * 7 + colIndex
                            val dayOfMonth = cellIndex - leadingBlanks + 1
                            if (dayOfMonth in 1..daysInMonth) {
                                val date = displayedMonth.atDay(dayOfMonth)
                                val entry = monthEntries[date]
                                CalendarDayCell(
                                    date = date,
                                    isToday = date == today,
                                    isSelected = date == selectedDate,
                                    isFuture = date.isAfter(today),
                                    entry = entry,
                                    onClick = { onSelectDay(date) },
                                    modifier = Modifier.weight(1f),
                                )
                            } else {
                                Spacer(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 54.dp),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(CalendarPalette.Line.copy(alpha = 0.7f)),
            )
            Spacer(modifier = Modifier.height(10.dp))

            val legendText = buildAnnotatedString {
                append("月格上的吉、小吉、凶是当日日签；")
                appendInlineContent("journal_dot", "朱砂圆点")
                append(" 表示写过手记或自评。")
            }
            val legendInlineContent = mapOf(
                "journal_dot" to InlineTextContent(
                    Placeholder(
                        width = 8.sp,
                        height = 8.sp,
                        placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter,
                    ),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(1.dp)
                            .clip(CircleShape)
                            .background(CalendarPalette.Seal),
                    )
                },
            )
            Text(
                text = legendText,
                inlineContent = legendInlineContent,
                color = CalendarPalette.Muted,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun MonthStepButton(
    symbol: String,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(5.dp))
            .clickable(
                role = Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
        color = CalendarPalette.Surface,
        shape = RoundedCornerShape(5.dp),
        border = BorderStroke(1.dp, CalendarPalette.Line),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = symbol,
                color = CalendarPalette.Ink,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun CalendarDayCell(
    date: LocalDate,
    isToday: Boolean,
    isSelected: Boolean,
    isFuture: Boolean,
    entry: DayRecordSnapshot?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hexagram = entry?.originalHexId?.let { HexagramEngine.get(it) }
    val grade = entry?.calendarGrade
    val hasJournal = entry?.hasJournal == true

    val bgColor = when {
        isSelected -> CalendarPalette.DaySelectedBg
        isFuture -> CalendarPalette.DayFutureBg
        else -> CalendarPalette.DayDefaultBg
    }
    val borderColor = if (isSelected) CalendarPalette.Seal else Color.Transparent
    val dayNumberColor = if (isFuture) CalendarPalette.DayFutureText else CalendarPalette.Ink

    val a11yDescription = buildString {
        append(date.toString())
        if (hexagram != null) {
            append("，")
            append(hexagram.title)
            append("，日签")
            append(grade?.label ?: "未评")
        }
        if (hasJournal) {
            append("，有手记")
        }
        if (isToday) {
            append("，今天")
        }
    }

    Column(
        modifier = modifier
            .heightIn(min = 54.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(bgColor)
            .border(width = if (isSelected) 1.5.dp else 1.dp, color = borderColor, shape = RoundedCornerShape(5.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = a11yDescription
                selected = isSelected
            }
            .padding(horizontal = 1.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Text(
                text = date.dayOfMonth.toString(),
                style = TextStyle(
                    color = dayNumberColor,
                    fontSize = 15.sp,
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                    textDecoration = if (isToday) TextDecoration.Underline else TextDecoration.None,
                    fontFeatureSettings = "tnum",
                ),
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            if (hasJournal) {
                Box(
                    modifier = Modifier
                        .offset(x = 2.dp, y = 1.dp)
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(CalendarPalette.Seal),
                )
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        if (grade != null) {
            DayGradeTag(grade = grade)
        } else if (hexagram != null) {
            DayTagChip(
                text = "已起卦",
                bg = XuanColors.tagNeutralBg,
                fg = XuanColors.tagNeutralText,
            )
        } else {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
internal fun DayGradeTag(
    grade: CalendarGrade,
    prefix: String = "",
) {
    val tone: GradeTagTone = grade.toTagTone()
    val (bg, fg) = tone.themedColors()
    DayTagChip(
        text = "$prefix${grade.label}",
        bg = bg,
        fg = fg,
    )
}

@Composable
internal fun DayTagChip(
    text: String,
    bg: Color,
    fg: Color,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(3.dp))
            .background(bg)
            .padding(horizontal = 2.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = fg,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            lineHeight = 12.sp,
        )
    }
}
