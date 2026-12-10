package io.github.mossener.dailyhexagram.lifecycle

import io.github.mossener.dailyhexagram.core.RelationKind
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZonedDateTime

enum class RolloverNodeKind {
    SAMPLE,
    DAILY,
    CATALOG,
    RECORD,
    FLIP,
    RELATION,
}

data class RolloverTrailEntry(
    val hexId: Int,
    val kind: RolloverNodeKind,
    val recordDate: LocalDate? = null,
    val flippedLineIndex: Int? = null,
    val relationKind: RelationKind? = null,
)

data class RolloverState(
    val momentDay: LocalDate,
    val calDay: LocalDate,
    val displayedMonth: YearMonth,
    val trail: List<RolloverTrailEntry>,
    val yaoOpen: Boolean = false,
)

data class RolloverResult(
    val state: RolloverState,
    val didRollOver: Boolean,
    val shouldFlushDrafts: Boolean,
    val shouldReloadBaseForNewDay: Boolean,
)

/**
 * Pure state transition mirroring `dateRollover()` in `src/page.html`.
 */
object RolloverStateReducer {
    private const val MIDNIGHT_BUFFER_MILLIS = 90L
    private const val MIN_TIMER_DELAY_MILLIS = 100L

    fun reduce(
        current: RolloverState,
        newToday: LocalDate,
        newDayBaseEntry: RolloverTrailEntry,
    ): RolloverResult {
        if (newToday == current.momentDay) {
            return RolloverResult(
                state = current,
                didRollOver = false,
                shouldFlushDrafts = false,
                shouldReloadBaseForNewDay = false,
            )
        }

        val priorDay = current.momentDay
        val movedCalendarToNewDay = current.calDay == priorDay
        val nextCalDay = if (movedCalendarToNewDay) newToday else current.calDay
        val nextMonth = if (movedCalendarToNewDay) YearMonth.from(newToday) else current.displayedMonth

        var nextYaoOpen = current.yaoOpen
        var shouldReloadBase = false

        val nextTrail: List<RolloverTrailEntry> = when {
            current.trail.size == 1 &&
                (current.trail[0].kind == RolloverNodeKind.SAMPLE || current.trail[0].kind == RolloverNodeKind.DAILY) -> {
                nextYaoOpen = false
                shouldReloadBase = true
                listOf(newDayBaseEntry)
            }

            current.trail.isNotEmpty() &&
                (current.trail[0].kind == RolloverNodeKind.SAMPLE || current.trail[0].kind == RolloverNodeKind.DAILY) -> {
                val root = current.trail[0]
                val convertedRoot = when (root.kind) {
                    RolloverNodeKind.DAILY -> root.copy(
                        kind = RolloverNodeKind.RECORD,
                        recordDate = root.recordDate ?: priorDay,
                    )
                    RolloverNodeKind.SAMPLE -> root.copy(
                        kind = RolloverNodeKind.CATALOG,
                        recordDate = null,
                    )
                    else -> root
                }
                listOf(convertedRoot) + current.trail.drop(1)
            }

            else -> current.trail
        }

        return RolloverResult(
            state = current.copy(
                momentDay = newToday,
                calDay = nextCalDay,
                displayedMonth = nextMonth,
                trail = nextTrail,
                yaoOpen = nextYaoOpen,
            ),
            didRollOver = true,
            shouldFlushDrafts = true,
            shouldReloadBaseForNewDay = shouldReloadBase,
        )
    }

    fun millisUntilNextMidnight(clock: Clock): Long {
        val now = ZonedDateTime.now(clock)
        val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
        val rawDelay = Duration.between(now, nextMidnight).toMillis() + MIDNIGHT_BUFFER_MILLIS
        return maxOf(MIN_TIMER_DELAY_MILLIS, rawDelay)
    }
}
