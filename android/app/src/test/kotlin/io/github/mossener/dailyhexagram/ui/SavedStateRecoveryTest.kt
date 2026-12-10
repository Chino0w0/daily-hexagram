package io.github.mossener.dailyhexagram.ui

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.mossener.dailyhexagram.core.PersonalGrade
import io.github.mossener.dailyhexagram.core.RelationKind
import io.github.mossener.dailyhexagram.data.content.ReadingRepository
import io.github.mossener.dailyhexagram.data.local.DailyHexagramDatabase
import io.github.mossener.dailyhexagram.data.repository.DailyRepository
import io.github.mossener.dailyhexagram.data.repository.HexagramRandomizer
import io.github.mossener.dailyhexagram.ui.calendar.CalendarViewModel
import io.github.mossener.dailyhexagram.ui.navigation.AppDestination
import io.github.mossener.dailyhexagram.ui.navigation.DailyHexagramViewModel
import io.github.mossener.dailyhexagram.ui.navigation.ReadingMethod
import io.github.mossener.dailyhexagram.ui.navigation.TrailNode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
class SavedStateRecoveryTest {

    private lateinit var database: DailyHexagramDatabase
    private lateinit var readingRepository: ReadingRepository
    private lateinit var dailyRepository: DailyRepository

    private val fixedDate = LocalDate.of(2026, 12, 10)
    private val fixedClock = Clock.fixed(Instant.parse("2026-12-10T09:00:00Z"), ZoneOffset.UTC)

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
    fun savedStateHandleRestoresNavTrailMethodYaociSearchAndPendingDraftAcrossRecreation() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        try {
            val navSavedState = SavedStateHandle()
            val calSavedState = SavedStateHandle()

            // Process 1: mutate navigation, search, detail tabs/yaoci, calendar selection & pending draft
            val navVm1 = DailyHexagramViewModel(
                readingRepository = readingRepository,
                dailyRecordPort = dailyRepository,
                dateProvider = { fixedDate },
                savedStateHandle = navSavedState,
            )
            navVm1.updateLibraryQuery("同人")
            navVm1.openFromCatalog(13)
            navVm1.openRelation(RelationKind.HU) // #44 天风姤
            navVm1.selectReadingMethod(ReadingMethod.HELOU)
            navVm1.expandYaociAndScroll()
            navVm1.selectTab(AppDestination.CALENDAR)

            val calVm1 = CalendarViewModel(
                dailyRecordPort = dailyRepository,
                readingRepository = readingRepository,
                clock = fixedClock,
                debounceMillis = 550L,
                savedStateHandle = calSavedState,
            )
            advanceUntilIdle()

            val pastDay = LocalDate.of(2026, 11, 20)
            calVm1.selectDay(pastDay, syncMonth = true)
            advanceUntilIdle()
            calVm1.updateFeeling("未落盘的草稿内容")
            calVm1.updateSelfRating(PersonalGrade.SMALL_GOOD)
            // Simulate process death BEFORE 550ms debounce fires (do NOT advance 550ms or flush!).

            // Process 2: recreate both ViewModels using the saved SavedStateHandles (and fresh bundles).
            val recreatedNavState = SavedStateHandle(navSavedState.keys().associateWith { navSavedState.get<Any?>(it) })
            val recreatedCalState = SavedStateHandle(calSavedState.keys().associateWith { calSavedState.get<Any?>(it) })

            val navVm2 = DailyHexagramViewModel(
                readingRepository = readingRepository,
                dailyRecordPort = dailyRepository,
                dateProvider = { fixedDate },
                savedStateHandle = recreatedNavState,
            )
            val restoredNav = navVm2.uiState.value
            assertEquals(AppDestination.CALENDAR, restoredNav.currentTab)
            assertEquals("同人", restoredNav.libraryQuery)
            assertEquals(listOf(13), restoredNav.libraryResults.map { it.id })
            assertEquals(ReadingMethod.HELOU, restoredNav.detail.selectedMethod)
            assertTrue(restoredNav.detail.yaociExpanded)
            assertEquals(2, restoredNav.trail.size)
            assertTrue(restoredNav.trail[0] is TrailNode.Catalog)
            assertEquals(13, restoredNav.trail[0].hexId)
            assertTrue(restoredNav.trail[1] is TrailNode.Relation)
            assertEquals(44, restoredNav.trail[1].hexId)

            val calVm2 = CalendarViewModel(
                dailyRecordPort = dailyRepository,
                readingRepository = readingRepository,
                clock = fixedClock,
                debounceMillis = 550L,
                savedStateHandle = recreatedCalState,
            )
            assertEquals(pastDay, calVm2.uiState.value.selectedDate)
            assertEquals(YearMonth.of(2026, 11), calVm2.uiState.value.displayedMonth)
            assertEquals("未落盘的草稿内容", calVm2.uiState.value.draftFeeling)
            assertEquals(PersonalGrade.SMALL_GOOD, calVm2.uiState.value.draftSelfRating)

            // Let debounce finish in Process 2 -> pending draft persists to Room!
            advanceTimeBy(600L)
            calVm2.awaitFlush()
            advanceUntilIdle()

            val persisted = dailyRepository.getDay(pastDay)
            assertNotNull(persisted)
            assertEquals("未落盘的草稿内容", persisted!!.feeling)
            assertEquals(PersonalGrade.SMALL_GOOD, persisted.selfRating)
        } finally {
            Dispatchers.resetMain()
        }
    }
}
