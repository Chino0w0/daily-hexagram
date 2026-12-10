package io.github.mossener.dailyhexagram.lifecycle

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import io.github.mossener.dailyhexagram.core.RelationKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
class DateRolloverTest {

    @Test
    fun sameDayRolloverIsNoOp() {
        val day = LocalDate.of(2026, 12, 31)
        val initial = RolloverState(
            momentDay = day,
            calDay = day,
            displayedMonth = YearMonth.of(2026, 12),
            trail = listOf(RolloverTrailEntry(hexId = 13, kind = RolloverNodeKind.SAMPLE)),
            yaoOpen = true,
        )

        val result = RolloverStateReducer.reduce(
            current = initial,
            newToday = day,
            newDayBaseEntry = RolloverTrailEntry(hexId = 13, kind = RolloverNodeKind.SAMPLE),
        )

        assertFalse(result.didRollOver)
        assertFalse(result.shouldFlushDrafts)
        assertFalse(result.shouldReloadBaseForNewDay)
        assertEquals(initial, result.state)
    }

    @Test
    fun yearEndRolloverResetsRootDailyAndAdvancesCalDayWhenOnPriorToday() {
        val dec31 = LocalDate.of(2026, 12, 31)
        val jan1 = LocalDate.of(2027, 1, 1)
        val initial = RolloverState(
            momentDay = dec31,
            calDay = dec31,
            displayedMonth = YearMonth.of(2026, 12),
            trail = listOf(RolloverTrailEntry(hexId = 30, kind = RolloverNodeKind.DAILY, recordDate = dec31)),
            yaoOpen = true,
        )
        val newBase = RolloverTrailEntry(hexId = 13, kind = RolloverNodeKind.SAMPLE)

        val result = RolloverStateReducer.reduce(
            current = initial,
            newToday = jan1,
            newDayBaseEntry = newBase,
        )

        assertTrue(result.didRollOver)
        assertTrue(result.shouldFlushDrafts)
        assertTrue(result.shouldReloadBaseForNewDay)
        assertEquals(jan1, result.state.momentDay)
        assertEquals(jan1, result.state.calDay)
        assertEquals(YearMonth.of(2027, 1), result.state.displayedMonth)
        assertEquals(listOf(newBase), result.state.trail)
        assertFalse(result.state.yaoOpen)
    }

    @Test
    fun rolloverConvertsDerivedDailyToRecordAndSampleToCatalogWhileKeepingHistoricalCalDay() {
        val dec31 = LocalDate.of(2026, 12, 31)
        val olderCalDay = LocalDate.of(2026, 12, 15)
        val jan1 = LocalDate.of(2027, 1, 1)

        val dailyDerivedState = RolloverState(
            momentDay = dec31,
            calDay = olderCalDay,
            displayedMonth = YearMonth.of(2026, 12),
            trail = listOf(
                RolloverTrailEntry(hexId = 13, kind = RolloverNodeKind.DAILY, recordDate = dec31),
                RolloverTrailEntry(hexId = 44, kind = RolloverNodeKind.RELATION, relationKind = RelationKind.HU),
            ),
            yaoOpen = true,
        )

        val dailyResult = RolloverStateReducer.reduce(
            current = dailyDerivedState,
            newToday = jan1,
            newDayBaseEntry = RolloverTrailEntry(hexId = 13, kind = RolloverNodeKind.SAMPLE),
        )

        assertTrue(dailyResult.didRollOver)
        assertFalse(dailyResult.shouldReloadBaseForNewDay)
        assertEquals(olderCalDay, dailyResult.state.calDay)
        assertEquals(YearMonth.of(2026, 12), dailyResult.state.displayedMonth)
        assertEquals(RolloverNodeKind.RECORD, dailyResult.state.trail[0].kind)
        assertEquals(dec31, dailyResult.state.trail[0].recordDate)
        assertEquals(RolloverNodeKind.RELATION, dailyResult.state.trail[1].kind)
        assertTrue(dailyResult.state.yaoOpen)

        val sampleDerivedState = RolloverState(
            momentDay = dec31,
            calDay = dec31,
            displayedMonth = YearMonth.of(2026, 12),
            trail = listOf(
                RolloverTrailEntry(hexId = 13, kind = RolloverNodeKind.SAMPLE),
                RolloverTrailEntry(hexId = 33, kind = RolloverNodeKind.FLIP, flippedLineIndex = 0),
            ),
            yaoOpen = false,
        )

        val sampleResult = RolloverStateReducer.reduce(
            current = sampleDerivedState,
            newToday = jan1,
            newDayBaseEntry = RolloverTrailEntry(hexId = 13, kind = RolloverNodeKind.SAMPLE),
        )

        assertEquals(jan1, sampleResult.state.calDay)
        assertEquals(RolloverNodeKind.CATALOG, sampleResult.state.trail[0].kind)
        assertEquals(RolloverNodeKind.FLIP, sampleResult.state.trail[1].kind)
    }

    @Test
    fun millisUntilNextMidnightIncludesBufferAndHandlesYearBoundary() {
        val clock = Clock.fixed(Instant.parse("2026-12-31T23:59:59Z"), ZoneOffset.UTC)
        val delayMs = RolloverStateReducer.millisUntilNextMidnight(clock)
        assertEquals(1090L, delayMs)
    }

    @Test
    fun monitorDetectsDateChangeOnBroadcastAndCheckNow() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var currentInstant = Instant.parse("2026-12-31T23:59:00Z")
        val mutableClock = object : Clock() {
            override fun getZone(): ZoneId = ZoneOffset.UTC
            override fun withZone(zone: ZoneId): Clock = this
            override fun instant(): Instant = currentInstant
        }

        val observedDates = mutableListOf<LocalDate>()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val monitor = DateRolloverMonitor(
            context = context,
            clock = mutableClock,
            onDateChanged = { observedDates.add(it) },
        )

        monitor.startIn(scope)
        assertTrue(observedDates.isEmpty())

        currentInstant = Instant.parse("2027-01-01T00:00:05Z")
        context.sendBroadcast(Intent(Intent.ACTION_DATE_CHANGED))
        org.robolectric.shadows.ShadowLooper.idleMainLooper()

        assertEquals(listOf(LocalDate.of(2027, 1, 1)), observedDates)
        monitor.stop()
        scope.cancel()
    }
}
