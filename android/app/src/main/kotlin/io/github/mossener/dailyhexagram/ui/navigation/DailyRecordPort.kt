package io.github.mossener.dailyhexagram.ui.navigation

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
    val selfRating: PersonalGrade? = null,
    val updatedAt: String = "",
) {
    val hasJournal: Boolean
        get() = feeling.isNotBlank() || (selfRating != null && selfRating != PersonalGrade.UNRATED)
}

interface DailyRecordPort {
    fun observeDay(localDate: String): Flow<DayRecordSnapshot?>

    fun observeMonth(yearMonth: String): Flow<List<DayRecordSnapshot>>

    suspend fun drawToday(now: LocalDate): DayRecordSnapshot

    suspend fun saveJournal(
        localDate: String,
        feeling: String,
        selfRating: PersonalGrade?,
        today: LocalDate,
    )
}
