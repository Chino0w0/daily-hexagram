package io.github.mossener.dailyhexagram.ui.navigation

import io.github.mossener.dailyhexagram.core.PersonalGrade
import io.github.mossener.dailyhexagram.data.content.ReadingRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.security.SecureRandom
import java.time.Instant
import java.time.LocalDate

/**
 * In-memory P2 stub for [DailyRecordPort]; P3 swaps in Room-backed DailyRepository.
 */
class InMemoryDailyRecordPort(
    private val readingRepository: ReadingRepository,
    private val randomHexId: () -> Int = { SecureRandom().nextInt(64) + 1 },
    private val nowInstant: () -> Instant = { Instant.now() },
) : DailyRecordPort {

    private val mutex = Mutex()
    private val records = MutableStateFlow<Map<String, DayRecordSnapshot>>(emptyMap())

    override fun observeDay(localDate: String): Flow<DayRecordSnapshot?> =
        records.map { it[localDate] }.distinctUntilChanged()

    override fun observeMonth(yearMonth: String): Flow<List<DayRecordSnapshot>> =
        records.map { map ->
            map.values
                .filter { it.localDate.startsWith(yearMonth) }
                .sortedBy { it.localDate }
        }.distinctUntilChanged()

    override suspend fun drawToday(now: LocalDate): DayRecordSnapshot = mutex.withLock {
        val dateKey = now.toString()
        val existing = records.value[dateKey]
        if (existing?.originalHexId != null) {
            return existing
        }
        val hexId = randomHexId().coerceIn(1, 64)
        val gradeAtCast = readingRepository.calendarGradeOf(hexId)?.label
        val nowIso = nowInstant().toString()
        val next = (existing ?: DayRecordSnapshot(localDate = dateKey)).copy(
            originalHexId = hexId,
            gradeAtCast = gradeAtCast,
            castAt = nowIso,
            contentVersion = readingRepository.bundle.contentVersion,
            updatedAt = nowIso,
        )
        records.value = records.value + (dateKey to next)
        next
    }

    override suspend fun saveJournal(
        localDate: String,
        feeling: String,
        selfRating: PersonalGrade?,
        today: LocalDate,
    ) {
        val parsedDate = LocalDate.parse(localDate)
        require(!parsedDate.isAfter(today)) {
            "Cannot save journal for future date: $localDate"
        }
        val normalizedFeeling = feeling.take(MAX_FEELING_CHARS)
        val normalizedRating = selfRating?.takeUnless { it == PersonalGrade.UNRATED }

        mutex.withLock {
            val existing = records.value[localDate]
            val nowIso = nowInstant().toString()
            val updated = (existing ?: DayRecordSnapshot(localDate = localDate)).copy(
                feeling = normalizedFeeling,
                selfRating = normalizedRating,
                updatedAt = nowIso,
            )
            if (updated.originalHexId == null && !updated.hasJournal) {
                records.value = records.value - localDate
            } else {
                records.value = records.value + (localDate to updated)
            }
        }
    }

    companion object {
        const val MAX_FEELING_CHARS: Int = 2000
    }
}
