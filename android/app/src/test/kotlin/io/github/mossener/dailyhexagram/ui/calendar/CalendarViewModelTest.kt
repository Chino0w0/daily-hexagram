package io.github.mossener.dailyhexagram.ui.calendar

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.mossener.dailyhexagram.core.PersonalGrade
import io.github.mossener.dailyhexagram.data.content.ReadingRepository
import io.github.mossener.dailyhexagram.data.local.DailyHexagramDatabase
import io.github.mossener.dailyhexagram.data.repository.DailyRepository
import io.github.mossener.dailyhexagram.data.repository.HexagramRandomizer
import io.github.mossener.dailyhexagram.ui.navigation.DailyRecordPort
import io.github.mossener.dailyhexagram.ui.navigation.DayRecordSnapshot
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.util.concurrent.Executor

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class CalendarViewModelTest {

    private lateinit var database: DailyHexagramDatabase
    private lateinit var readingRepository: ReadingRepository
    private lateinit var dailyRepository: DailyRepository

    // January 31, 2026 so nextMonth() clamps 31 -> 28 in Feb 2026.
    private val fixedClock = Clock.fixed(Instant.parse("2026-01-31T10:00:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val directExecutor = Executor { runnable -> runnable.run() }
        database = Room.inMemoryDatabaseBuilder(context, DailyHexagramDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor(directExecutor)
            .setTransactionExecutor(directExecutor)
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
    fun delayedFirstDayResultCannotOverwriteAnExistingJournal() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val today = LocalDate.now(fixedClock)
            val target = today.minusMonths(1)
            val original = "只有手记、没有起卦的历史记录"
            dailyRepository.saveJournal(target, original, PersonalGrade.SMALL_GOOD, today)
            val firstResult = CompletableDeferred<Unit>()
            val port = object : DailyRecordPort by dailyRepository {
                override fun observeDay(localDate: String): Flow<DayRecordSnapshot?> = flow {
                    if (localDate == target.toString()) firstResult.await()
                    emitAll(dailyRepository.observeDay(localDate))
                }
            }
            val vm = CalendarViewModel(port, readingRepository, clock = fixedClock)
            advanceUntilIdle()
            // A confirmed empty date is editable; a pending query is not.
            assertTrue(vm.uiState.value.canEditJournal)
            vm.previousMonth()
            advanceUntilIdle()
            assertEquals(target, vm.uiState.value.selectedDate)
            assertFalse(vm.uiState.value.canEditJournal)
            vm.saveNow()
            vm.updateSelfRating(PersonalGrade.BAD)
            vm.updateFeeling("尚未加载时的回调")
            advanceUntilIdle()
            vm.awaitFlush()
            assertEquals(original, dailyRepository.getDay(target)?.feeling)
            assertEquals(PersonalGrade.SMALL_GOOD, dailyRepository.getDay(target)?.selfRating)

            firstResult.complete(Unit)
            advanceUntilIdle()
            assertTrue(vm.uiState.value.canEditJournal)
            assertEquals(original, vm.uiState.value.draftFeeling)
            vm.updateSelfRating(PersonalGrade.GOOD)
            vm.saveNow()
            vm.awaitFlush()
            assertEquals(original, dailyRepository.getDay(target)?.feeling)
            assertEquals(PersonalGrade.GOOD, dailyRepository.getDay(target)?.selfRating)

            // A → B → A before the collector runs still reloads A.
            vm.jumpToToday()
            vm.previousMonth()
            advanceUntilIdle()
            assertTrue(vm.uiState.value.canEditJournal)
            assertEquals(original, vm.uiState.value.draftFeeling)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun monthNavigationClampsDayOfMonthDebounceAndRolloverFlushDrafts() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        try {
            val viewModel = CalendarViewModel(
                dailyRecordPort = dailyRepository,
                readingRepository = readingRepository,
                clock = fixedClock,
                debounceMillis = 550L,
            )
            advanceUntilIdle()

            // Edit Jan 31 without waiting 550ms, then immediately switch month -> flushDraft runs!
            viewModel.updateFeeling("月末随笔")
            viewModel.updateSelfRating(PersonalGrade.GOOD)
            viewModel.nextMonth()
            viewModel.awaitFlush()
            advanceUntilIdle()

            assertEquals(YearMonth.of(2026, 2), viewModel.uiState.value.displayedMonth)
            assertEquals(LocalDate.of(2026, 2, 28), viewModel.uiState.value.selectedDate)

            val savedJan31 = dailyRepository.getDay(LocalDate.of(2026, 1, 31))
            assertNotNull(savedJan31)
            assertEquals("月末随笔", savedJan31!!.feeling)
            assertEquals(PersonalGrade.GOOD, savedJan31.selfRating)

            // Verify 550ms debounce auto-save when staying on past day (Jan 15)
            viewModel.selectDay(LocalDate.of(2026, 1, 15), syncMonth = true)
            advanceUntilIdle()
            viewModel.updateFeeling("自动防抖保存测试")
            advanceTimeBy(549L)
            assertEquals(JournalSaveStatus.SAVING, viewModel.uiState.value.saveStatus)
            assertNull(dailyRepository.getDay(LocalDate.of(2026, 1, 15)))

            advanceTimeBy(2L)
            viewModel.awaitFlush()
            advanceUntilIdle()

            val savedJan15 = dailyRepository.getDay(LocalDate.of(2026, 1, 15))
            assertNotNull(savedJan15)
            assertEquals("自动防抖保存测试", savedJan15!!.feeling)
            assertEquals(JournalSaveStatus.SAVED, viewModel.uiState.value.saveStatus)

            // Verify onDateRollover flushes pending draft and advances selectedDate when on priorToday
            viewModel.jumpToToday()
            advanceUntilIdle()
            viewModel.updateFeeling("跨日手记草稿")
            viewModel.onDateRollover(LocalDate.of(2026, 2, 1))
            viewModel.awaitFlush()
            advanceUntilIdle()

            assertEquals(LocalDate.of(2026, 2, 1), viewModel.uiState.value.today)
            assertEquals(LocalDate.of(2026, 2, 1), viewModel.uiState.value.selectedDate)
            assertEquals(YearMonth.of(2026, 2), viewModel.uiState.value.displayedMonth)
            assertEquals("跨日手记草稿", dailyRepository.getDay(LocalDate.of(2026, 1, 31))?.feeling)
        } finally {
            Dispatchers.resetMain()
        }
    }
}
