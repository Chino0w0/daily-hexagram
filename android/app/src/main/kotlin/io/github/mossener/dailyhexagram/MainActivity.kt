package io.github.mossener.dailyhexagram

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import io.github.mossener.dailyhexagram.data.content.ReadingRepository
import io.github.mossener.dailyhexagram.ui.navigation.DailyHexagramApp
import io.github.mossener.dailyhexagram.ui.navigation.DailyHexagramViewModel
import io.github.mossener.dailyhexagram.ui.navigation.InMemoryDailyRecordPort
import io.github.mossener.dailyhexagram.ui.theme.XuanPaperTheme

class MainActivity : ComponentActivity() {
    private val viewModel: DailyHexagramViewModel by viewModels {
        val readingRepository = ReadingRepository(applicationContext)
        val dailyRecordPort = InMemoryDailyRecordPort(readingRepository)
        DailyHexagramViewModel.Factory(
            readingRepository = readingRepository,
            dailyRecordPort = dailyRecordPort,
        )
    }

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
        setContent {
            XuanPaperTheme {
                DailyHexagramApp(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshDateIfNeeded()
    }
}
