package io.github.mossener.dailyhexagram.reminder

import java.time.Clock
import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime

object ReminderTimeCalculator {
    /**
     * Computes the next local trigger [ZonedDateTime] for `(hour, minute)` in [clock]'s zone.
     *
     * Uses [ZonedDateTime] calendar-day arithmetic so DST spring-forward / fall-back transitions
     * preserve local wall-clock time while producing an accurate elapsed [Duration].
     *
     * When today's occurrence is not strictly later than `now + minLead`, rolls to tomorrow.
     */
    fun computeNextTrigger(
        hour: Int,
        minute: Int,
        clock: Clock = Clock.systemDefaultZone(),
        minLead: Duration = Duration.ZERO,
    ): ZonedDateTime {
        require(hour in 0..23) { "hour must be 0..23, got $hour" }
        require(minute in 0..59) { "minute must be 0..59, got $minute" }
        require(!minLead.isNegative) { "minLead must not be negative, got $minLead" }

        val now = ZonedDateTime.now(clock)
        val threshold = now.toInstant().plus(minLead)
        val targetTime = LocalTime.of(hour, minute)
        var candidate = ZonedDateTime.of(now.toLocalDate(), targetTime, now.zone)
        if (!candidate.toInstant().isAfter(threshold)) {
            candidate = ZonedDateTime.of(now.toLocalDate().plusDays(1), targetTime, now.zone)
        }
        return candidate
    }

    /**
     * Computes the deterministic elapsed [Duration] from `clock.instant()` until the next
     * local `(hour, minute)` trigger.
     */
    fun computeDelay(
        hour: Int,
        minute: Int,
        clock: Clock = Clock.systemDefaultZone(),
        minLead: Duration = Duration.ZERO,
    ): Duration {
        val nowInstant = clock.instant()
        val next = computeNextTrigger(
            hour = hour,
            minute = minute,
            clock = clock,
            minLead = minLead,
        )
        return Duration.between(nowInstant, next.toInstant()).coerceAtLeast(Duration.ZERO)
    }

    private fun Duration.coerceAtLeast(minimum: Duration): Duration =
        if (this < minimum) minimum else this
}
