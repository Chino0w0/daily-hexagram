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
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import io.github.mossener.dailyhexagram.ui.calendar.CalendarScreen
import io.github.mossener.dailyhexagram.ui.calendar.CalendarViewModel
import io.github.mossener.dailyhexagram.ui.components.BrandSealIcon
import io.github.mossener.dailyhexagram.ui.components.YiIcons
import io.github.mossener.dailyhexagram.ui.detail.HexagramDetailScreen
import io.github.mossener.dailyhexagram.ui.library.LibraryScreen
import io.github.mossener.dailyhexagram.ui.theme.XuanPaperPalette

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
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val libraryGridState = rememberLazyGridState()
    val lifecycleOwner = LocalLifecycleOwner.current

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
        containerColor = XuanPaperPalette.Paper,
        topBar = {
            XuanBrandTopBar(
                onBrandClick = {
                    calendarViewModel.flushDraft()
                    viewModel.selectTab(AppDestination.TODAY)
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
}

@Composable
private fun XuanBrandTopBar(
    onBrandClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(XuanPaperPalette.HeaderSurface)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(role = Role.Button, onClick = onBrandClick)
                .semantics { contentDescription = "一日一卦，返回今日" }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            BrandSealIcon(size = 34.dp)
            Column {
                Text(
                    text = "一日一卦",
                    color = XuanPaperPalette.Ink,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    lineHeight = 22.sp,
                    letterSpacing = 1.sp,
                )
                Text(
                    text = "易经手记",
                    color = XuanPaperPalette.Muted,
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                    letterSpacing = 1.8.sp,
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = XuanPaperPalette.Line)
    }
}

@Composable
private fun XuanBottomNavigationBar(
    highlightedTab: AppDestination,
    onSelectTab: (AppDestination) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(thickness = 1.dp, color = XuanPaperPalette.Line)
        NavigationBar(
            containerColor = XuanPaperPalette.HeaderSurface,
            contentColor = XuanPaperPalette.Slate,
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
                        selectedIconColor = XuanPaperPalette.NavActiveInk,
                        selectedTextColor = XuanPaperPalette.NavActiveInk,
                        indicatorColor = XuanPaperPalette.NavActiveBg,
                        unselectedIconColor = XuanPaperPalette.Slate,
                        unselectedTextColor = XuanPaperPalette.Slate,
                    ),
                    modifier = Modifier.testTag("nav_tab_${destination.name}"),
                )
            }
        }
    }
}
