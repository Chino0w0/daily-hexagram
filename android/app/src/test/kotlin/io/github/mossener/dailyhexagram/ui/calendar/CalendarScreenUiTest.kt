package io.github.mossener.dailyhexagram.ui.calendar

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.mossener.dailyhexagram.data.content.ReadingRepository
import io.github.mossener.dailyhexagram.data.local.DailyHexagramDatabase
import io.github.mossener.dailyhexagram.data.repository.DailyRepository
import io.github.mossener.dailyhexagram.data.repository.HexagramRandomizer
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
class CalendarScreenUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var database: DailyHexagramDatabase
    private lateinit var readingRepository: ReadingRepository
    private lateinit var dailyRepository: DailyRepository

    private val fixedClock = Clock.fixed(Instant.parse("2026-01-31T10:00:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() {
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
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun calendarScreenDisplaysFourDayStatesAndLegend() {
        runBlocking {
            dailyRepository.drawToday(LocalDate.of(2026, 1, 31))
        }

        val viewModel = CalendarViewModel(
            dailyRecordPort = dailyRepository,
            readingRepository = readingRepository,
            clock = fixedClock,
        )

        var openedHexId: Int? = null
        composeRule.setContent {
            CalendarScreen(
                viewModel = viewModel,
                onOpenHexagramDetail = { hexId, _ -> openedHexId = hexId },
            )
        }

        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithText("天火同人").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("2026年1月").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("天火同人").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("查阅本卦 ›").performScrollTo().performClick()
        assertEquals(13, openedHexId)

        // Select past uncast day (Jan 10)
        composeRule.onNodeWithContentDescription("2026-01-10").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithText("当天没有起卦记录").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("可以补写手记，过去的日期不补抽。").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("保存手记").performScrollTo().assertIsDisplayed()

        // Navigate to Feb 2026 (future month) -> editor hidden!
        composeRule.onNodeWithContentDescription("下个月").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5000) {
            composeRule.onAllNodesWithText("这一天还没到").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("2026年2月").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("这一天还没到").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("保存手记").assertDoesNotExist()
    }
}
