package io.github.mossener.dailyhexagram.ui.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mossener.dailyhexagram.core.Hexagram
import io.github.mossener.dailyhexagram.core.PersonalGrade
import io.github.mossener.dailyhexagram.data.repository.DailyRepository
import io.github.mossener.dailyhexagram.ui.components.GradeTag
import io.github.mossener.dailyhexagram.ui.components.toTagTone
import io.github.mossener.dailyhexagram.ui.navigation.DayRecordSnapshot
import java.time.DayOfWeek
import java.time.LocalDate

@Composable
fun DayRecordAndJournalPanel(
    uiState: CalendarUiState,
    onOpenHexagramDetail: (hexId: Int, date: LocalDate) -> Unit,
    onDrawToday: () -> Unit,
    onSelectPersonalGrade: (PersonalGrade) -> Unit,
    onUpdateFeeling: (String) -> Unit,
    onSaveNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = CalendarPalette.Surface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, CalendarPalette.Line),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = if (uiState.isTodaySelected) "今日手记" else "每日手记",
                color = CalendarPalette.Seal,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
            )
            Text(
                text = formatSelectedDayHeading(uiState.selectedDate),
                color = CalendarPalette.Ink,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                modifier = Modifier
                    .padding(top = 2.dp, bottom = 12.dp)
                    .semantics { heading() },
            )

            if (!uiState.selectedDayLoaded) {
                Text(
                    text = "正在读取当天记录…",
                    color = CalendarPalette.Muted,
                    fontSize = 14.sp,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
                return@Column
            }

            DayRecordSummaryCard(
                selectedDate = uiState.selectedDate,
                isToday = uiState.isTodaySelected,
                isFuture = uiState.isFutureSelected,
                entry = uiState.selectedEntry,
                hexagram = uiState.selectedHexagram,
                sourceDescription = uiState.selectedSourceDescription,
                isDrawing = uiState.isDrawing,
                onOpenHexagramDetail = onOpenHexagramDetail,
                onDrawToday = onDrawToday,
            )

            if (!uiState.isFutureSelected) {
                Spacer(modifier = Modifier.height(14.dp))
                JournalEditorCard(
                    feeling = uiState.draftFeeling,
                    selfRating = uiState.draftSelfRating,
                    saveStatus = uiState.saveStatus,
                    onSelectPersonalGrade = onSelectPersonalGrade,
                    onUpdateFeeling = onUpdateFeeling,
                    onSaveNow = onSaveNow,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DayRecordSummaryCard(
    selectedDate: LocalDate,
    isToday: Boolean,
    isFuture: Boolean,
    entry: DayRecordSnapshot?,
    hexagram: Hexagram?,
    sourceDescription: String,
    isDrawing: Boolean,
    onOpenHexagramDetail: (hexId: Int, date: LocalDate) -> Unit,
    onDrawToday: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(CalendarPalette.RecordBoxBg)
            .padding(12.dp),
    ) {
        if (hexagram != null && entry?.originalHexId != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "当日本卦",
                    color = CalendarPalette.Muted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                entry.calendarGrade?.let { grade ->
                    GradeTag(
                        text = "日签 · ${grade.label}",
                        tone = grade.toTagTone(),
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = hexagram.title,
                    color = CalendarPalette.Ink,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 20.sp,
                )
                TextButton(
                    onClick = { onOpenHexagramDetail(hexagram.id, selectedDate) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(
                        text = "查阅本卦 ›",
                        color = CalendarPalette.Seal,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Text(
                text = sourceDescription,
                color = CalendarPalette.Slate,
                fontSize = 13.sp,
                lineHeight = 20.sp,
            )
        } else {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = when {
                        isFuture -> "这一天还没到"
                        isToday -> "今天还没有起卦"
                        else -> "当天没有起卦记录"
                    },
                    color = CalendarPalette.Ink,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                if (isToday) {
                    TextButton(
                        onClick = onDrawToday,
                        enabled = !isDrawing,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(
                            text = if (isDrawing) "起卦中…" else "起今日卦 ›",
                            color = CalendarPalette.Seal,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = when {
                    isFuture -> "到这一天时再来记下亲身感受。"
                    isToday -> "可以先写感受，也可以为今天起一卦。"
                    else -> "可以补写手记，过去的日期不补抽。"
                },
                color = CalendarPalette.Slate,
                fontSize = 13.sp,
                lineHeight = 20.sp,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JournalEditorCard(
    feeling: String,
    selfRating: PersonalGrade,
    saveStatus: JournalSaveStatus,
    onSelectPersonalGrade: (PersonalGrade) -> Unit,
    onUpdateFeeling: (String) -> Unit,
    onSaveNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "这一天的自评",
                color = CalendarPalette.Ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "（可选）",
                color = CalendarPalette.Muted,
                fontSize = 13.sp,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PersonalGrade.entries.forEach { grade ->
                val isSelected = grade == selfRating
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .widthIn(min = 48.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            if (isSelected) CalendarPalette.ChipSelectedBg else CalendarPalette.ChipBg,
                        )
                        .border(
                            width = 1.dp,
                            color = if (isSelected) CalendarPalette.ChipSelectedBorder else CalendarPalette.Line,
                            shape = RoundedCornerShape(4.dp),
                        )
                        .clickable(role = Role.RadioButton) { onSelectPersonalGrade(grade) }
                        .semantics {
                            selected = isSelected
                            contentDescription = "自评：${grade.label}"
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = grade.label,
                        color = if (isSelected) CalendarPalette.ChipSelectedText else CalendarPalette.Ink,
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "我的切身感受",
                color = CalendarPalette.Ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = "${feeling.length}/${DailyRepository.MAX_FEELING_LENGTH}",
                color = CalendarPalette.Muted,
                fontSize = 12.sp,
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        OutlinedTextField(
            value = feeling,
            onValueChange = onUpdateFeeling,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 120.dp),
            placeholder = {
                Text(
                    text = "今天发生了什么？哪一句卦辞与你的经历相应？",
                    color = CalendarPalette.Muted,
                    fontSize = 14.sp,
                )
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = CalendarPalette.Surface,
                unfocusedContainerColor = CalendarPalette.Surface,
                focusedBorderColor = CalendarPalette.Seal,
                unfocusedBorderColor = CalendarPalette.Line,
                focusedTextColor = CalendarPalette.Ink,
                unfocusedTextColor = CalendarPalette.Ink,
                cursorColor = CalendarPalette.Seal,
            ),
            shape = RoundedCornerShape(5.dp),
            maxLines = 8,
        )

        Spacer(modifier = Modifier.height(10.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = when (saveStatus) {
                    JournalSaveStatus.SAVING -> "正在保存…"
                    JournalSaveStatus.SAVED -> "手记已保存"
                    JournalSaveStatus.ERROR -> "保存失败，请重试"
                    JournalSaveStatus.IDLE -> "输入后会自动保存"
                },
                color = if (saveStatus == JournalSaveStatus.ERROR) CalendarPalette.Seal else CalendarPalette.Muted,
                fontSize = 12.sp,
                modifier = Modifier.semantics {
                    liveRegion = LiveRegionMode.Polite
                },
            )

            Button(
                onClick = onSaveNow,
                shape = RoundedCornerShape(5.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CalendarPalette.Seal,
                    contentColor = CalendarPalette.OnSeal,
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(
                    text = "保存手记",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

private fun formatSelectedDayHeading(date: LocalDate): String {
    val weekChar = when (date.dayOfWeek) {
        DayOfWeek.MONDAY -> "一"
        DayOfWeek.TUESDAY -> "二"
        DayOfWeek.WEDNESDAY -> "三"
        DayOfWeek.THURSDAY -> "四"
        DayOfWeek.FRIDAY -> "五"
        DayOfWeek.SATURDAY -> "六"
        DayOfWeek.SUNDAY -> "日"
    }
    return "${date.monthValue}月${date.dayOfMonth}日 · 周$weekChar"
}
