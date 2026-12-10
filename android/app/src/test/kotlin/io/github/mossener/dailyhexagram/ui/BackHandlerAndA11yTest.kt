package io.github.mossener.dailyhexagram.ui

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.mossener.dailyhexagram.data.content.ReadingRepository
import io.github.mossener.dailyhexagram.data.local.DailyHexagramDatabase
import io.github.mossener.dailyhexagram.data.repository.DailyRepository
import io.github.mossener.dailyhexagram.data.repository.HexagramRandomizer
import io.github.mossener.dailyhexagram.ui.calendar.CalendarViewModel
import io.github.mossener.dailyhexagram.ui.navigation.AppDestination
import io.github.mossener.dailyhexagram.ui.navigation.DailyHexagramApp
import io.github.mossener.dailyhexagram.ui.navigation.DailyHexagramViewModel
import io.github.mossener.dailyhexagram.ui.theme.XuanPaperTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class BackHandlerAndA11yTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val testDispatcher = UnconfinedTestDispatcher()
    private val fixedClock = Clock.fixed(Instant.parse("2026-12-10T10:00:00Z"), ZoneOffset.UTC)
    private val fixedToday = LocalDate.of(2026, 12, 10)

    private lateinit var database: DailyHexagramDatabase
    private lateinit var readingRepository: ReadingRepository
    private lateinit var dailyRepository: DailyRepository
    private lateinit var viewModel: DailyHexagramViewModel
    private lateinit var calendarViewModel: CalendarViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, DailyHexagramDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        readingRepository = ReadingRepository(context)
        dailyRepository = DailyRepository(
            database = database,
            readingRepository = readingRepository,
            randomizer = object : HexagramRandomizer {
                override fun nextHexagramId(): Int = 13
            },
            clock = fixedClock,
        )
        viewModel = DailyHexagramViewModel(
            readingRepository = readingRepository,
            dailyRecordPort = dailyRepository,
            dateProvider = { fixedToday },
        )
        calendarViewModel = CalendarViewModel(
            dailyRecordPort = dailyRepository,
            readingRepository = readingRepository,
            clock = fixedClock,
            debounceMillis = 10_000L,
        )
    }

    @After
    fun tearDown() {
        database.close()
        Dispatchers.resetMain()
    }

    @Test
    fun systemBackUnwindsExactlyLikeSourcePathBanner() {
        runBlocking {
            val pastRepo = DailyRepository(
                database = database,
                readingRepository = readingRepository,
                randomizer = object : HexagramRandomizer {
                    override fun nextHexagramId(): Int = 14
                },
                clock = Clock.fixed(Instant.parse("2026-12-01T08:00:00Z"), ZoneOffset.UTC),
            )
            pastRepo.drawToday(LocalDate.of(2026, 12, 1))
        }

        composeRule.setContent {
            XuanPaperTheme {
                DailyHexagramApp(
                    viewModel = viewModel,
                    calendarViewModel = calendarViewModel,
                )
            }
        }
        composeRule.waitForIdle()

        val dispatcher = composeRule.activity.onBackPressedDispatcher

        // At TODAY sample root, BackHandler is disabled so system back exits normally.
        assertFalse(dispatcher.hasEnabledCallbacks())

        // Flip 初九 -> #33 天山遁, then open 互卦 -> #44 天风姤
        composeRule.onNodeWithTag("hexagram_line_0").performScrollTo().performClick()
        composeRule.onNodeWithText("天山遁").performScrollTo().assertIsDisplayed()
        assertTrue(dispatcher.hasEnabledCallbacks())

        composeRule.onNodeWithTag("related_HU").performScrollTo().performClick()
        composeRule.onNodeWithText("天风姤").performScrollTo().assertIsDisplayed()

        // System back #1 pops Relation -> #33 天山遁
        composeRule.runOnUiThread { dispatcher.onBackPressed() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("天山遁").performScrollTo().assertIsDisplayed()

        // System back #2 pops Flip -> #13 天火同人 (Sample root -> BackHandler disabled)
        composeRule.runOnUiThread { dispatcher.onBackPressed() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("天火同人").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("source_path_banner").assertDoesNotExist()
        assertFalse(dispatcher.hasEnabledCallbacks())

        // Catalog flow: LIBRARY -> search "13" -> open #13 -> flip 九五 -> #30 离为火
        composeRule.onNodeWithTag("nav_tab_${AppDestination.LIBRARY.name}").performClick()
        composeRule.onNodeWithTag("library_search_input").performTextInput("13")
        composeRule.onNodeWithTag("library_item_13").performClick()
        composeRule.onNodeWithText("天火同人").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("返回卦库").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("hexagram_line_4").performScrollTo().performClick()
        composeRule.onNodeWithText("离为火").performScrollTo().assertIsDisplayed()

        // System back unwinds Flip -> Catalog #13 -> LIBRARY (preserving query "13") -> TODAY
        composeRule.runOnUiThread { dispatcher.onBackPressed() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("天火同人").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("返回卦库").performScrollTo().assertIsDisplayed()

        composeRule.runOnUiThread { dispatcher.onBackPressed() }
        composeRule.waitForIdle()
        assertEquals(AppDestination.LIBRARY, viewModel.uiState.value.currentTab)
        assertEquals("13", viewModel.uiState.value.libraryQuery)
        composeRule.onNodeWithText("1 / 64 卦").assertIsDisplayed()

        composeRule.runOnUiThread { dispatcher.onBackPressed() }
        composeRule.waitForIdle()
        assertEquals(AppDestination.TODAY, viewModel.uiState.value.currentTab)
        assertFalse(dispatcher.hasEnabledCallbacks())

        // Record flow: CALENDAR -> select 2026-12-01 -> 查阅本卦 -> 错卦 -> system back -> CALENDAR preserving selectedDate
        composeRule.onNodeWithTag("nav_tab_${AppDestination.CALENDAR.name}").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("2026-12-01，火天大有，日签吉").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithText("火天大有").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("查阅本卦 ›").performScrollTo().performClick()
        composeRule.onNodeWithText("火天大有").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("返回日历").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("related_CUO").performScrollTo().performClick()
        composeRule.onNodeWithText("水地比").performScrollTo().assertIsDisplayed()

        composeRule.runOnUiThread { dispatcher.onBackPressed() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("火天大有").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("返回日历").performScrollTo().assertIsDisplayed()

        composeRule.runOnUiThread { dispatcher.onBackPressed() }
        composeRule.waitForIdle()
        assertEquals(AppDestination.CALENDAR, viewModel.uiState.value.currentTab)
        assertEquals(LocalDate.of(2026, 12, 1), calendarViewModel.uiState.value.selectedDate)
    }

    @Test
    fun talkBackSemanticsLiveRegionsHeadingsAndTouchTargetsAreEnforced() {
        runBlocking {
            dailyRepository.drawToday(fixedToday)
            dailyRepository.saveJournal(
                localDate = fixedToday,
                feeling = "同人于野",
                selfRating = io.github.mossener.dailyhexagram.core.PersonalGrade.GOOD,
                today = fixedToday,
            )
        }

        composeRule.setContent {
            XuanPaperTheme {
                DailyHexagramApp(
                    viewModel = viewModel,
                    calendarViewModel = calendarViewModel,
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithText("今日本卦").fetchSemanticsNodes().isNotEmpty()
        }

        val minTouchPx = with(composeRule.density) { 48.dp.toPx() } - 0.5f
        val isHeading = SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)
        val isPoliteLiveRegion = SemanticsMatcher.expectValue(
            SemanticsProperties.LiveRegion,
            LiveRegionMode.Polite,
        )

        // Exact yao button label and >=48dp touch height
        val yao0 = composeRule.onNodeWithContentDescription("翻转初爻，初九，阳爻")
            .performScrollTo()
            .assertIsDisplayed()
        assertTrue(yao0.fetchSemanticsNode().size.height >= minTouchPx)

        // Headings & polite live region on detail screen
        composeRule.onNode(hasText("今日一卦") and isHeading()).performScrollTo().assertIsDisplayed()
        composeRule.onNode(hasText("天火同人") and isHeading()).performScrollTo().assertIsDisplayed()
        composeRule.onNode(hasText("四种解读") and isHeading()).performScrollTo().assertIsDisplayed()
        composeRule.onNode(hasText("六爻爻辞") and isHeading()).performScrollTo().assertIsDisplayed()
        composeRule.onNode(hasText("关联卦") and isHeading()).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithContentDescription("今日本卦，天火同人，日签 · 吉")
            .performScrollTo()
            .assert(isPoliteLiveRegion)

        // >=48dp touch height on reading tabs & expand yaoci button
        assertTrue(
            composeRule.onNodeWithTag("reading_tab_HELOU")
                .performScrollTo()
                .fetchSemanticsNode().size.height >= minTouchPx,
        )
        assertTrue(
            composeRule.onNodeWithText("读六爻爻辞")
                .performScrollTo()
                .fetchSemanticsNode().size.height >= minTouchPx,
        )

        // Flip line -> polite live region on SourcePathBanner
        composeRule.onNodeWithTag("hexagram_line_0").performScrollTo().performClick()
        composeRule.onNodeWithText("天火同人 → 翻初爻 → 天山遁")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("source_path_banner").assertIsDisplayed()

        // Calendar screen: exact cell description, >=48dp controls, polite save status
        composeRule.onNodeWithTag("nav_tab_${AppDestination.CALENDAR.name}").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithText("手记已保存").fetchSemanticsNodes().isNotEmpty()
        }

        val todayCell = composeRule.onNodeWithContentDescription("2026-12-10，天火同人，日签吉，有手记，今天")
            .performScrollTo()
            .assertIsDisplayed()
        assertTrue(todayCell.fetchSemanticsNode().size.height >= minTouchPx)

        val prevMonthBtn = composeRule.onNodeWithContentDescription("上个月").performScrollTo()
        val nextMonthBtn = composeRule.onNodeWithContentDescription("下个月").performScrollTo()
        val todayBtn = composeRule.onNodeWithText("今天").performScrollTo()
        assertTrue(prevMonthBtn.fetchSemanticsNode().size.height >= minTouchPx)
        assertTrue(prevMonthBtn.fetchSemanticsNode().size.width >= minTouchPx)
        assertTrue(nextMonthBtn.fetchSemanticsNode().size.height >= minTouchPx)
        assertTrue(nextMonthBtn.fetchSemanticsNode().size.width >= minTouchPx)
        assertTrue(todayBtn.fetchSemanticsNode().size.height >= minTouchPx)

        composeRule.onNodeWithText("2026年12月").performScrollTo().assert(isHeading)
        composeRule.onNodeWithText("12月10日 · 周四").performScrollTo().assert(isHeading)
        composeRule.onNodeWithText("手记已保存").performScrollTo().assert(isPoliteLiveRegion)
        assertTrue(
            composeRule.onNodeWithContentDescription("自评：小吉")
                .performScrollTo()
                .fetchSemanticsNode().size.height >= minTouchPx,
        )
        assertTrue(
            composeRule.onNodeWithText("保存手记")
                .performScrollTo()
                .fetchSemanticsNode().size.height >= minTouchPx,
        )
    }

    @Test
    @Config(qualifiers = "w320dp-h800dp-xhdpi")
    fun compactWidth320dpAnd200PercentFontScaleRenderWithoutClippingOrOverlap() {
        assertCompactWidthAnd200FontScale(widthDp = 320)
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-xhdpi")
    fun compactWidth360dpAnd200PercentFontScaleRenderWithoutClippingOrOverlap() {
        assertCompactWidthAnd200FontScale(widthDp = 360)
    }

    private fun assertCompactWidthAnd200FontScale(widthDp: Int) {
        runBlocking {
            dailyRepository.drawToday(fixedToday)
        }

        composeRule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(
                    density = baseDensity.density,
                    fontScale = 2.0f,
                ),
            ) {
                XuanPaperTheme {
                    DailyHexagramApp(
                        viewModel = viewModel,
                        calendarViewModel = calendarViewModel,
                    )
                }
            }
        }
        composeRule.waitForIdle()

        val maxRightPx = with(composeRule.density) { widthDp.dp.toPx() } + 2f

        fun assertWithinWidth(bounds: Rect, label: String) {
            assertTrue("$label width should be > 0, got $bounds", bounds.width > 0f)
            assertTrue("$label height should be > 0, got $bounds", bounds.height > 0f)
            assertTrue(
                "$label right=${bounds.right} exceeds maxRightPx=$maxRightPx",
                bounds.right <= maxRightPx,
            )
            assertTrue("$label left=${bounds.left} < 0", bounds.left >= -2f)
        }

        // Detail screen at compact width + 200% fontScale
        assertWithinWidth(
            composeRule.onNode(hasText("今日一卦") and isHeading()).performScrollTo().assertIsDisplayed().getBoundsInRoot(),
            "detail_heading",
        )
        assertWithinWidth(
            composeRule.onNode(hasText("天火同人") and isHeading()).performScrollTo().assertIsDisplayed().getBoundsInRoot(),
            "hero_title",
        )
        assertWithinWidth(
            composeRule.onNodeWithText("点爻翻转").performScrollTo().assertIsDisplayed().getBoundsInRoot(),
            "diagram_hint",
        )

        // Scroll bottom tab row into view once so all 4 tabs are simultaneously in viewport, then measure without re-scrolling
        composeRule.onNodeWithTag("reading_tab_HELOU").performScrollTo()
        val tabTags = listOf("reading_tab_GUA", "reading_tab_TUAN", "reading_tab_XIANG", "reading_tab_HELOU")
        val tabBounds = tabTags.map { tag ->
            composeRule.onNodeWithTag(tag).assertIsDisplayed().getBoundsInRoot().also {
                assertWithinWidth(it, tag)
            }
        }
        for (i in tabBounds.indices) {
            for (j in i + 1 until tabBounds.size) {
                assertFalse(
                    "Reading tabs $i and $j overlap: ${tabBounds[i]} vs ${tabBounds[j]}",
                    tabBounds[i].overlaps(tabBounds[j]),
                )
            }
        }

        // Library screen at 320dp + 200% fontScale
        composeRule.onNodeWithTag("nav_tab_${AppDestination.LIBRARY.name}").performClick()
        composeRule.waitForIdle()
        assertWithinWidth(
            composeRule.onNodeWithText("64 / 64 卦").assertIsDisplayed().getBoundsInRoot(),
            "library_count",
        )
        assertWithinWidth(
            composeRule.onNodeWithTag("library_item_1").assertIsDisplayed().getBoundsInRoot(),
            "library_item_1",
        )
        composeRule.onNodeWithTag("library_grid").performScrollToNode(hasTestTag("library_item_13"))
        assertWithinWidth(
            composeRule.onNodeWithTag("library_item_13").assertIsDisplayed().getBoundsInRoot(),
            "library_item_13",
        )

        // Calendar screen at 320dp + 200% fontScale
        composeRule.onNodeWithTag("nav_tab_${AppDestination.CALENDAR.name}").performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithText("2026年12月").fetchSemanticsNodes().isNotEmpty()
        }
        assertWithinWidth(
            composeRule.onNodeWithText("2026年12月").performScrollTo().assertIsDisplayed().getBoundsInRoot(),
            "month_title",
        )
        assertWithinWidth(
            composeRule.onNodeWithContentDescription("2026-12-10，天火同人，日签吉，今天")
                .performScrollTo()
                .assertIsDisplayed()
                .getBoundsInRoot(),
            "today_cell",
        )
        assertWithinWidth(
            composeRule.onNodeWithText("保存手记").performScrollTo().assertIsDisplayed().getBoundsInRoot(),
            "save_button",
        )
    }
}

private fun androidx.compose.ui.test.SemanticsNodeInteraction.getBoundsInRoot(): Rect =
    fetchSemanticsNode().boundsInRoot
