package io.github.mossener.dailyhexagram.reminder

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderTimeCalculatorTest {

    @Test
    fun sameDayUpcomingTargetComputesExactRemainingDelay() {
        val zone = ZoneId.of("Asia/Shanghai")
        val now = ZonedDateTime.of(2026, 12, 10, 7, 15, 0, 0, zone)
        val clock = Clock.fixed(now.toInstant(), zone)

        val delay = ReminderTimeCalculator.computeDelay(hour = 8, minute = 0, clock = clock)

        assertEquals(Duration.ofMinutes(45), delay)
    }

    @Test
    fun exactTargetOrPastTimeTodayRollsOverToNextDay() {
        val zone = ZoneId.of("Asia/Shanghai")

        val exactClock = Clock.fixed(
            ZonedDateTime.of(2026, 12, 10, 8, 0, 0, 0, zone).toInstant(),
            zone,
        )
        assertEquals(
            Duration.ofHours(24),
            ReminderTimeCalculator.computeDelay(hour = 8, minute = 0, clock = exactClock),
        )

        val pastClock = Clock.fixed(
            ZonedDateTime.of(2026, 12, 10, 21, 30, 0, 0, zone).toInstant(),
            zone,
        )
        assertEquals(
            Duration.ofHours(23).plusMinutes(30),
            ReminderTimeCalculator.computeDelay(hour = 21, minute = 0, clock = pastClock),
        )
    }

    @Test
    fun minLeadGuardRollsNearNowTriggerToTomorrow() {
        val zone = ZoneId.of("Asia/Shanghai")
        val now = ZonedDateTime.of(2026, 12, 10, 7, 58, 0, 0, zone)
        val clock = Clock.fixed(now.toInstant(), zone)

        val delay = ReminderTimeCalculator.computeDelay(
            hour = 8,
            minute = 0,
            clock = clock,
            minLead = Duration.ofMinutes(5),
        )

        assertEquals(Duration.ofHours(24).plusMinutes(2), delay)
    }

    @Test
    fun dstSpringForwardDayUsesReal23HourElapsedDuration() {
        val zone = ZoneId.of("America/New_York")
        // 2026-03-08 02:00 jumps to 03:00 in America/New_York
        val beforeDst = ZonedDateTime.of(2026, 3, 7, 8, 0, 0, 0, zone)
        val clock = Clock.fixed(beforeDst.toInstant(), zone)

        val next = ReminderTimeCalculator.computeNextTrigger(hour = 8, minute = 0, clock = clock)
        val delay = ReminderTimeCalculator.computeDelay(hour = 8, minute = 0, clock = clock)

        assertEquals(8, next.hour)
        assertEquals(0, next.minute)
        assertEquals(8, next.dayOfMonth)
        assertEquals(Duration.ofHours(23), delay)
    }

    @Test
    fun dstFallBackDayUsesReal25HourElapsedDuration() {
        val zone = ZoneId.of("America/New_York")
        // 2026-11-01 02:00 falls back to 01:00 in America/New_York
        val beforeFallBack = ZonedDateTime.of(2026, 10, 31, 21, 0, 0, 0, zone)
        val clock = Clock.fixed(beforeFallBack.toInstant(), zone)

        val next = ReminderTimeCalculator.computeNextTrigger(hour = 21, minute = 0, clock = clock)
        val delay = ReminderTimeCalculator.computeDelay(hour = 21, minute = 0, clock = clock)

        assertEquals(21, next.hour)
        assertEquals(0, next.minute)
        assertEquals(1, next.dayOfMonth)
        assertEquals(11, next.monthValue)
        assertEquals(Duration.ofHours(25), delay)
    }

    @Test
    fun crossesLocalMidnightCleanlyInUtcPlus8() {
        val zone = ZoneId.of("Asia/Shanghai")
        val lateNight = ZonedDateTime.of(2026, 12, 10, 23, 50, 0, 0, zone)
        val clock = Clock.fixed(lateNight.toInstant(), zone)

        val delay = ReminderTimeCalculator.computeDelay(hour = 8, minute = 0, clock = clock)

        assertEquals(Duration.ofHours(8).plusMinutes(10), delay)
    }
}
