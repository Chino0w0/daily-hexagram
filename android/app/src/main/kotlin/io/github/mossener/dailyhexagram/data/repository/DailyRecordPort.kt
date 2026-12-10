package io.github.mossener.dailyhexagram.data.repository

import io.github.mossener.dailyhexagram.core.CalendarGrade
import io.github.mossener.dailyhexagram.core.PersonalGrade
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

data class DayRecordSnapshot(
    val localDate: String,
    val originalHexId: Int? = null,
    val gradeAtCast: String? = null,
    val castAt: String? = null,
    val contentVersion: String? = null,
    val feeling: String = "",
    val selfRating: String? = null,
    val updatedAt: String = "",
) {
    val calendarGrade: CalendarGrade?
        get() = gradeAtCast?.let(CalendarGrade::fromLabel)

    val personalGrade: PersonalGrade
        get() = PersonalGrade.fromStorageValue(selfRating)

    val hasJournal: Boolean
        get() = feeling.isNotBlank() || personalGrade != PersonalGrade.UNRATED
}

interface DailyRecordPort {
    fun observeDay(localDate: String): Flow<DayRecordSnapshot?>

    fun observeMonth(yearMonth: String): Flow<List<DayRecordSnapshot>>

    suspend fun drawToday(now: LocalDate): DayRecordSnapshot

    suspend fun saveJournal(
        localDate: LocalDate,
        feeling: String,
        selfRating: PersonalGrade?,
        today: LocalDate,
    )

    suspend fun saveJournal(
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
}
