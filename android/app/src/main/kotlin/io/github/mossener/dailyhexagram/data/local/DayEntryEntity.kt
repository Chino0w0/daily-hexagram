package io.github.mossener.dailyhexagram.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room persistence entity for a single local calendar day (`YYYY-MM-DD`).
 *
 * Once [originalHexId] is set, it is immutable for that date; journal edits
 * only update [feeling], [selfRating], and [updatedAt].
 */
@Entity(tableName = "day_entries")
data class DayEntryEntity(
    @PrimaryKey
    val localDate: String,
    val originalHexId: Int? = null,
    val gradeAtCast: String? = null,
    val castAt: String? = null,
    val contentVersion: String? = null,
    val feeling: String = "",
    val selfRating: String? = null,
    val updatedAt: String = "",
)
