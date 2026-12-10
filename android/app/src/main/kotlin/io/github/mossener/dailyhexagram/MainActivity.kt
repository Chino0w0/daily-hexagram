package io.github.mossener.dailyhexagram

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import io.github.mossener.dailyhexagram.data.content.ReadingRepository
import io.github.mossener.dailyhexagram.data.local.DailyHexagramDatabase
import io.github.mossener.dailyhexagram.data.repository.DailyRepository
import io.github.mossener.dailyhexagram.lifecycle.DateRolloverMonitor
import io.github.mossener.dailyhexagram.ui.calendar.CalendarViewModel
import io.github.mossener.dailyhexagram.ui.navigation.DailyHexagramApp
import io.github.mossener.dailyhexagram.ui.navigation.DailyHexagramViewModel
import io.github.mossener.dailyhexagram.ui.theme.XuanPaperTheme

class MainActivity : ComponentActivity() {
    private val readingRepository by lazy(LazyThreadSafetyMode.NONE) {
        ReadingRepository(applicationContext)
    }

    private val dailyRepository by lazy(LazyThreadSafetyMode.NONE) {
        val db = DailyHexagramDatabase.getInstance(applicationContext)
        DailyRepository(
            database = db,
            readingRepository = readingRepository,
        )
    }

    private val viewModel: DailyHexagramViewModel by viewModels {
        DailyHexagramViewModel.Factory(
            readingRepository = readingRepository,
            dailyRecordPort = dailyRepository,
        )
    }

    private val calendarViewModel: CalendarViewModel by viewModels {
        CalendarViewModel.Factory(
            dailyRecordPort = dailyRepository,
            readingRepository = readingRepository,
        )
    }

    private lateinit var dateRolloverMonitor: DateRolloverMonitor

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                Color.parseColor("#FCFBF5"),
                Color.parseColor("#FCFBF5"),
            ),
            navigationBarStyle = SystemBarStyle.light(
                Color.parseColor("#FCFBF5"),
                Color.parseColor("#FCFBF5"),
            ),
        )
        super.onCreate(savedInstanceState)

        dateRolloverMonitor = DateRolloverMonitor(
            context = applicationContext,
            onDateChanged = { newToday ->
                calendarViewModel.onDateRollover(newToday)
                viewModel.onDateRollover(newToday)
            },
        )
        lifecycle.addObserver(dateRolloverMonitor)

        setContent {
            XuanPaperTheme {
                DailyHexagramApp(
                    viewModel = viewModel,
                    calendarViewModel = calendarViewModel,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        dateRolloverMonitor.checkNow()
        viewModel.refreshDateIfNeeded()
    }
}
