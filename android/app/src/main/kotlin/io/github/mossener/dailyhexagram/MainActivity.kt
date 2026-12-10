package io.github.mossener.dailyhexagram

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import io.github.mossener.dailyhexagram.data.backup.BackupRepository
import io.github.mossener.dailyhexagram.data.content.ReadingRepository
import io.github.mossener.dailyhexagram.data.local.DailyHexagramDatabase
import io.github.mossener.dailyhexagram.data.preferences.ThemeMode
import io.github.mossener.dailyhexagram.data.preferences.ThemePreferencesRepository
import io.github.mossener.dailyhexagram.data.repository.DailyRepository
import io.github.mossener.dailyhexagram.lifecycle.DateRolloverMonitor
import io.github.mossener.dailyhexagram.reminder.ReminderSettingsSection
import io.github.mossener.dailyhexagram.ui.calendar.CalendarViewModel
import io.github.mossener.dailyhexagram.ui.navigation.AppDestination
import io.github.mossener.dailyhexagram.ui.navigation.DailyHexagramApp
import io.github.mossener.dailyhexagram.ui.navigation.DailyHexagramViewModel
import io.github.mossener.dailyhexagram.ui.theme.XuanPaperTheme
import io.github.mossener.dailyhexagram.ui.theme.applyXuanEdgeToEdge
import io.github.mossener.dailyhexagram.ui.theme.resolveDarkTheme
import io.github.mossener.dailyhexagram.widget.DailyHexagramWidget
import io.github.mossener.dailyhexagram.widget.DailyHexagramWidgetUpdater
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val readingRepository by lazy(LazyThreadSafetyMode.NONE) {
        ReadingRepository(applicationContext)
    }

    private val database by lazy(LazyThreadSafetyMode.NONE) {
        DailyHexagramDatabase.getInstance(applicationContext)
    }

    private val dailyRepository by lazy(LazyThreadSafetyMode.NONE) {
        DailyRepository(
            database = database,
            readingRepository = readingRepository,
            onRecordChanged = {
                DailyHexagramWidgetUpdater.refreshAsync(applicationContext)
            },
        )
    }

    private val backupRepository by lazy(LazyThreadSafetyMode.NONE) {
        val versionName = runCatching {
            packageManager.getPackageInfo(packageName, 0).versionName
        }.getOrNull().orEmpty().ifBlank { BackupRepository.DEFAULT_APP_VERSION }
        BackupRepository(
            database = database,
            readingRepository = readingRepository,
            appVersion = versionName,
        )
    }

    private val themePreferencesRepository by lazy(LazyThreadSafetyMode.NONE) {
        ThemePreferencesRepository(applicationContext)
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
        applyXuanEdgeToEdge(darkTheme = false)
        super.onCreate(savedInstanceState)

        dateRolloverMonitor = DateRolloverMonitor(
            context = applicationContext,
            onDateChanged = { newToday ->
                calendarViewModel.onDateRollover(newToday)
                viewModel.onDateRollover(newToday)
                DailyHexagramWidgetUpdater.refreshAsync(applicationContext)
            },
        )
        lifecycle.addObserver(dateRolloverMonitor)

        if (savedInstanceState == null) {
            handleDeepLinkIntent(intent)
        }

        setContent {
            val themeMode by themePreferencesRepository.themeMode.collectAsStateWithLifecycle(
                initialValue = ThemeMode.SYSTEM,
            )
            val darkTheme = resolveDarkTheme(themeMode)

            LaunchedEffect(darkTheme) {
                applyXuanEdgeToEdge(darkTheme = darkTheme)
            }

            XuanPaperTheme(themeMode = themeMode, darkTheme = darkTheme) {
                DailyHexagramApp(
                    viewModel = viewModel,
                    calendarViewModel = calendarViewModel,
                    themeMode = themeMode,
                    onSelectThemeMode = { mode ->
                        lifecycleScope.launch {
                            themePreferencesRepository.setThemeMode(mode)
                        }
                    },
                    backupRepository = backupRepository,
                    onBackupImported = {
                        DailyHexagramWidgetUpdater.refreshAsync(applicationContext)
                    },
                    reminderSettingsSection = {
                        ReminderSettingsSection()
                    },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDeepLinkIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        dateRolloverMonitor.checkNow()
        viewModel.refreshDateIfNeeded()
    }

    private fun handleDeepLinkIntent(intent: Intent?) {
        val destination = intent?.getStringExtra(DailyHexagramWidget.EXTRA_OPEN_DESTINATION) ?: return
        intent.removeExtra(DailyHexagramWidget.EXTRA_OPEN_DESTINATION)
        when (destination) {
            DailyHexagramWidget.DESTINATION_CALENDAR -> {
                calendarViewModel.jumpToToday()
                viewModel.selectTab(AppDestination.CALENDAR)
            }
            DailyHexagramWidget.DESTINATION_TODAY -> {
                viewModel.selectTab(AppDestination.TODAY)
            }
        }
    }
}
