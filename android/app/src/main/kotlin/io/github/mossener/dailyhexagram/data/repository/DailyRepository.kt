package io.github.mossener.dailyhexagram.data.repository

import androidx.room.withTransaction
import io.github.mossener.dailyhexagram.core.PersonalGrade
import io.github.mossener.dailyhexagram.data.content.ReadingRepository
import io.github.mossener.dailyhexagram.data.local.DailyHexagramDatabase
import io.github.mossener.dailyhexagram.data.local.DayEntryDao
import io.github.mossener.dailyhexagram.data.local.DayEntryEntity
import io.github.mossener.dailyhexagram.ui.navigation.DailyRecordPort
import io.github.mossener.dailyhexagram.ui.navigation.DayRecordSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth

class DailyRepository(
    private val database: DailyHexagramDatabase,
    private val dao: DayEntryDao = database.dayEntryDao(),
    private val readingRepository: ReadingRepository,
    private val randomizer: HexagramRandomizer = SecureHexagramRandomizer(),
    private val clock: Clock = Clock.systemDefaultZone(),
    private val onRecordChanged: () -> Unit = {},
) : DailyRecordPort {
    private val writeMutex = Mutex()

    override fun observeDay(localDate: String): Flow<DayRecordSnapshot?> =
        dao.observeByDate(localDate).map { it?.toSnapshot() }

    override fun observeMonth(yearMonth: String): Flow<List<DayRecordSnapshot>> {
        val ym = YearMonth.parse(yearMonth)
        val startDate = ym.atDay(1).toString()
        val endDate = ym.atEndOfMonth().toString()
        return dao.observeByMonthRange(startDate, endDate).map { list ->
            list.map { it.toSnapshot() }
        }
    }

    suspend fun getDay(localDate: LocalDate): DayRecordSnapshot? =
        dao.getByDate(localDate.toString())?.toSnapshot()

    suspend fun getAllRecords(): List<DayRecordSnapshot> =
        dao.getAllOrdered().map { it.toSnapshot() }

    override suspend fun drawToday(now: LocalDate): DayRecordSnapshot =
        writeMutex.withLock {
            var didInsert = false
            val result = database.withTransaction {
                val dateKey = now.toString()
                val existing = dao.getByDate(dateKey)
                if (existing?.originalHexId != null) {
                    return@withTransaction existing.toSnapshot()
                }

                val hexId = randomizer.nextHexagramId()
                require(hexId in 1..64) { "Hexagram ID out of bounds: $hexId" }

                val grade = readingRepository.calendarGradeOf(hexId)?.label
                val contentVersion = readingRepository.bundle.contentVersion
                val nowIso = clock.instant().toString()

                val entry = DayEntryEntity(
                    localDate = dateKey,
                    originalHexId = hexId,
                    gradeAtCast = grade,
                    castAt = nowIso,
                    contentVersion = contentVersion,
                    feeling = existing?.feeling ?: "",
                    selfRating = existing?.selfRating,
                    updatedAt = nowIso,
                )
                dao.upsert(entry)
                didInsert = true
                entry.toSnapshot()
            }
            if (didInsert) {
                onRecordChanged()
            }
            result
        }

    override suspend fun saveJournal(
        localDate: String,
        feeling: String,
        selfRating: PersonalGrade?,
        today: LocalDate,
    ) {
        saveJournal(
            localDate = LocalDate.parse(localDate),
            feeling = feeling,
            selfRating = selfRating,
            today = today,
        )
    }

    override suspend fun saveJournal(
        localDate: LocalDate,
        feeling: String,
        selfRating: PersonalGrade?,
        today: LocalDate,
    ) {
        require(!localDate.isAfter(today)) {
            "Cannot save journal for future date $localDate (today is $today)"
        }

        val clampedFeeling = feeling.take(MAX_FEELING_LENGTH)
        val normalizedRating = selfRating?.takeIf { it != PersonalGrade.UNRATED }?.label
        val dateKey = localDate.toString()

        writeMutex.withLock {
            database.withTransaction {
                val existing = dao.getByDate(dateKey)
                if (existing?.originalHexId == null &&
                    clampedFeeling.isBlank() &&
                    normalizedRating == null
                ) {
                    if (existing != null) {
                        dao.deleteByDate(dateKey)
                    }
                    return@withTransaction
                }

                val nowIso = clock.instant().toString()
                val updated = DayEntryEntity(
                    localDate = dateKey,
                    originalHexId = existing?.originalHexId,
                    gradeAtCast = existing?.gradeAtCast,
                    castAt = existing?.castAt,
                    contentVersion = existing?.contentVersion,
                    feeling = clampedFeeling,
                    selfRating = normalizedRating,
                    updatedAt = nowIso,
                )
                dao.upsert(updated)
            }
            onRecordChanged()
        }
    }

    companion object {
        const val MAX_FEELING_LENGTH = 2000
    }
}

fun DayEntryEntity.toSnapshot(): DayRecordSnapshot {
    val parsedRating = PersonalGrade.fromStorageValue(selfRating).takeIf { it != PersonalGrade.UNRATED }
    return DayRecordSnapshot(
        localDate = localDate,
        originalHexId = originalHexId,
        gradeAtCast = gradeAtCast,
        castAt = castAt,
        contentVersion = contentVersion,
        feeling = feeling,
        selfRating = parsedRating,
        updatedAt = updatedAt,
    )
}
