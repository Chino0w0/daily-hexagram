package io.github.mossener.dailyhexagram.data.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface DayEntryDao {
    @Query("SELECT * FROM day_entries WHERE localDate = :localDate")
    fun observeByDate(localDate: String): Flow<DayEntryEntity?>

    @Query("SELECT * FROM day_entries WHERE localDate BETWEEN :startDate AND :endDate ORDER BY localDate ASC")
    fun observeByMonthRange(startDate: String, endDate: String): Flow<List<DayEntryEntity>>

    @Query("SELECT * FROM day_entries WHERE localDate = :localDate")
    suspend fun getByDate(localDate: String): DayEntryEntity?

    @Upsert
    suspend fun upsert(entry: DayEntryEntity)

    @Upsert
    suspend fun upsertAll(entries: List<DayEntryEntity>)

    @Query("DELETE FROM day_entries WHERE localDate = :localDate")
    suspend fun deleteByDate(localDate: String)

    @Query("SELECT * FROM day_entries ORDER BY localDate ASC")
    suspend fun getAllOrdered(): List<DayEntryEntity>
}
