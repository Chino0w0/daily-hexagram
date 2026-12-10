package io.github.mossener.dailyhexagram.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate

@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel,
    onOpenHexagramDetail: (hexId: Int, date: LocalDate) -> Unit,
    onDrawTodayComplete: (hexId: Int, date: LocalDate) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                viewModel.flushDraft()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            viewModel.flushDraft()
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CalendarPalette.Paper)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "易经手记",
                color = CalendarPalette.Seal,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
            )
            Text(
                text = "日历手记",
                color = CalendarPalette.Ink,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 32.sp,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .semantics { heading() },
            )
            Text(
                text = "对照每日卦象，记下亲身经历和心情。",
                color = CalendarPalette.Slate,
                fontSize = 14.sp,
                modifier = Modifier.padding(top = 2.dp),
            )
        }

        CalendarGrid(
            displayedMonth = uiState.displayedMonth,
            selectedDate = uiState.selectedDate,
            today = uiState.today,
            monthEntries = uiState.monthEntries,
            onPreviousMonth = viewModel::previousMonth,
            onNextMonth = viewModel::nextMonth,
            onJumpToToday = viewModel::jumpToToday,
            onSelectDay = { date -> viewModel.selectDay(date, syncMonth = false) },
        )

        DayRecordAndJournalPanel(
            uiState = uiState,
            onOpenHexagramDetail = { hexId, date ->
                viewModel.flushDraft()
                onOpenHexagramDetail(hexId, date)
            },
            onDrawToday = {
                viewModel.drawToday { snapshot ->
                    val hexId = snapshot.originalHexId ?: return@drawToday
                    onDrawTodayComplete(hexId, LocalDate.parse(snapshot.localDate))
                }
            },
            onSelectPersonalGrade = viewModel::updateSelfRating,
            onUpdateFeeling = viewModel::updateFeeling,
            onSaveNow = viewModel::saveNow,
        )

        Spacer(modifier = Modifier.height(8.dp))
    }
}
