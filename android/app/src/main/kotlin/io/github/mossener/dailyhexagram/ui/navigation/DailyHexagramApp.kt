package io.github.mossener.dailyhexagram.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.mossener.dailyhexagram.data.backup.BackupRepository
import io.github.mossener.dailyhexagram.data.local.DailyHexagramDatabase
import io.github.mossener.dailyhexagram.data.preferences.ThemeMode
import io.github.mossener.dailyhexagram.ui.calendar.CalendarScreen
import io.github.mossener.dailyhexagram.ui.calendar.CalendarViewModel
import io.github.mossener.dailyhexagram.ui.components.BrandSealIcon
import io.github.mossener.dailyhexagram.ui.components.YiIcons
import io.github.mossener.dailyhexagram.ui.detail.HexagramDetailScreen
import io.github.mossener.dailyhexagram.ui.library.LibraryScreen
import io.github.mossener.dailyhexagram.ui.settings.SettingsSheet
import io.github.mossener.dailyhexagram.ui.theme.XuanColors

@Composable
fun DailyHexagramApp(
    viewModel: DailyHexagramViewModel,
    modifier: Modifier = Modifier,
    calendarViewModel: CalendarViewModel = viewModel(
        factory = CalendarViewModel.Factory(
            dailyRecordPort = viewModel.dailyRecordPort,
            readingRepository = viewModel.readingRepository,
        ),
    ),
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onSelectThemeMode: (ThemeMode) -> Unit = {},
    backupRepository: BackupRepository? = null,
    onBackupImported: () -> Unit = {},
    reminderSettingsSection: @Composable () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val libraryGridState = rememberLazyGridState()
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val colors = XuanColors
    var showSettingsSheet by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, calendarViewModel, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    calendarViewModel.flushDraft()
                }
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.refreshDateIfNeeded()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            calendarViewModel.flushDraft()
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val canPopBack = uiState.currentTab != AppDestination.TODAY ||
        uiState.trail.size > 1 ||
        uiState.trail.firstOrNull() is TrailNode.Catalog ||
        uiState.trail.firstOrNull() is TrailNode.Record

    BackHandler(enabled = canPopBack) {
        if (uiState.currentTab == AppDestination.CALENDAR) {
            calendarViewModel.flushDraft()
        }
        viewModel.popBack()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.paper,
        topBar = {
            XuanBrandTopBar(
                onBrandClick = {
                    calendarViewModel.flushDraft()
                    viewModel.selectTab(AppDestination.TODAY)
                },
                onOpenSettings = {
                    calendarViewModel.flushDraft()
                    showSettingsSheet = true
                },
            )
        },
        bottomBar = {
            XuanBottomNavigationBar(
                highlightedTab = uiState.highlightedNavTab,
                onSelectTab = { destination ->
                    calendarViewModel.flushDraft()
                    viewModel.selectTab(destination)
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (uiState.currentTab) {
                AppDestination.TODAY -> {
                    HexagramDetailScreen(
                        detail = uiState.detail,
                        scrollToYaociTrigger = uiState.scrollToYaociTrigger,
                        scrollToTopTrigger = uiState.scrollToTopTrigger,
                        onDrawToday = viewModel::drawToday,
                        onGoToJournalToday = {
                            calendarViewModel.jumpToToday()
                            viewModel.goToJournalToday()
                        },
                        onReturnToToday = viewModel::returnToToday,
                        onPopBack = { viewModel.popBack() },
                        onFlipLine = viewModel::flipLine,
                        onSelectMethod = viewModel::selectReadingMethod,
                        onToggleYaoci = viewModel::toggleYaoci,
                        onExpandYaociAndScroll = viewModel::expandYaociAndScroll,
                        onOpenRelation = viewModel::openRelation,
                    )
                }

                AppDestination.LIBRARY -> {
                    LibraryScreen(
                        query = uiState.libraryQuery,
                        results = uiState.libraryResults,
                        onQueryChange = viewModel::updateLibraryQuery,
                        onClearQuery = viewModel::clearLibraryQuery,
                        onSelectHexagram = viewModel::openFromCatalog,
                        gridState = libraryGridState,
                    )
                }

                AppDestination.CALENDAR -> {
                    CalendarScreen(
                        viewModel = calendarViewModel,
                        onOpenHexagramDetail = { hexId, date ->
                            calendarViewModel.flushDraft()
                            viewModel.openFromRecord(hexId, date.toString())
                        },
                        onDrawTodayComplete = { hexId, date ->
                            calendarViewModel.flushDraft()
                            viewModel.openDrawnToday(hexId, date.toString())
                        },
                    )
                }
            }
        }
    }

    if (showSettingsSheet) {
        val resolvedBackupRepo = remember(backupRepository, context, viewModel.readingRepository) {
            backupRepository ?: BackupRepository(
                database = DailyHexagramDatabase.getInstance(context.applicationContext),
                readingRepository = viewModel.readingRepository,
            )
        }
        SettingsSheet(
            onDismiss = { showSettingsSheet = false },
            themeMode = themeMode,
            onSelectThemeMode = onSelectThemeMode,
            backupRepository = resolvedBackupRepo,
            onImportSuccess = onBackupImported,
            reminderSettingsSection = reminderSettingsSection,
        )
    }
}

@Composable
private fun XuanBrandTopBar(
    onBrandClick: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val colors = XuanColors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.headerSurface)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClick = onBrandClick)
                    .semantics { contentDescription = "一日一卦，返回今日" }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                BrandSealIcon(size = 34.dp)
                Column {
                    Text(
                        text = "一日一卦",
                        color = colors.ink,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        lineHeight = 22.sp,
                        letterSpacing = 1.sp,
                    )
                    Text(
                        text = "易经手记",
                        color = colors.muted,
                        fontSize = 10.sp,
                        lineHeight = 14.sp,
                        letterSpacing = 1.8.sp,
                    )
                }
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("top_bar_settings_button"),
            ) {
                Icon(
                    imageVector = YiIcons.Settings,
                    contentDescription = "设置与备份",
                    tint = colors.slate,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = colors.line)
    }
}

@Composable
private fun XuanBottomNavigationBar(
    highlightedTab: AppDestination,
    onSelectTab: (AppDestination) -> Unit,
) {
    val colors = XuanColors
    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(thickness = 1.dp, color = colors.line)
        NavigationBar(
            containerColor = colors.headerSurface,
            contentColor = colors.slate,
            tonalElevation = 0.dp,
        ) {
            AppDestination.entries.forEach { destination ->
                val selected = highlightedTab == destination
                val icon = when (destination) {
                    AppDestination.TODAY -> YiIcons.Today
                    AppDestination.LIBRARY -> YiIcons.Book
                    AppDestination.CALENDAR -> YiIcons.Calendar
                }
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelectTab(destination) },
                    icon = {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                    label = {
                        Text(
                            text = destination.label,
                            fontSize = 11.sp,
                            lineHeight = 13.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = colors.navActiveInk,
                        selectedTextColor = colors.navActiveInk,
                        indicatorColor = colors.navActiveBg,
                        unselectedIconColor = colors.slate,
                        unselectedTextColor = colors.slate,
                    ),
                    modifier = Modifier.testTag("nav_tab_${destination.name}"),
                )
            }
        }
    }
}
