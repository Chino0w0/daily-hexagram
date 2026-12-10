package io.github.mossener.dailyhexagram.data.backup

import io.github.mossener.dailyhexagram.data.local.DayEntryEntity
import kotlinx.serialization.Serializable

/**
 * Versioned JSON backup envelope for user daily hexagram records and journals.
 */
@Serializable
data class BackupEnvelope(
    val schemaVersion: Int,
    val exportedAt: String,
    val contentVersion: String,
    val appVersion: String,
    val checksumSha256: String,
    val entries: List<BackupDayEntry>,
)

/**
 * Serializable representation of a single day entry in a backup file.
 */
@Serializable
data class BackupDayEntry(
    val localDate: String,
    val originalHexId: Int? = null,
    val gradeAtCast: String? = null,
    val castAt: String? = null,
    val contentVersion: String? = null,
    val feeling: String = "",
    val selfRating: String? = null,
    val updatedAt: String = "",
)

/**
 * Conflict resolution strategy when importing records whose dates already exist locally.
 */
enum class ImportConflictMode(val label: String) {
    /** Keeps existing cast hexagrams and non-blank notes, filling missing days and blank fields. */
    MERGE_KEEP_EXISTING("保留现有并补缺"),

    /** Replaces conflicting local records with the imported entries. */
    OVERWRITE_CONFLICTS("覆盖冲突记录"),
}

/**
 * Preview summary computed before committing a backup import.
 */
data class BackupInspectResult(
    val envelope: BackupEnvelope,
    val total: Int,
    val newDays: Int,
    val conflictDays: Int,
    val skippedBlank: Int,
)

/**
 * Outcome counts returned after an atomic backup import completes.
 */
data class BackupImportResult(
    val insertedCount: Int,
    val mergedCount: Int,
    val overwrittenCount: Int,
    val skippedCount: Int,
)

/**
 * Thrown when a backup JSON payload fails schema, checksum, or field validation.
 */
class BackupValidationException(
    message: String,
    cause: Throwable? = null,
) : IllegalArgumentException(message, cause)

internal fun DayEntryEntity.toBackupEntry(): BackupDayEntry = BackupDayEntry(
    localDate = localDate,
    originalHexId = originalHexId,
    gradeAtCast = gradeAtCast,
    castAt = castAt,
    contentVersion = contentVersion,
    feeling = feeling,
    selfRating = selfRating,
    updatedAt = updatedAt,
)

internal fun BackupDayEntry.isBlankEntry(): Boolean =
    originalHexId == null && feeling.isBlank() && selfRating.isNullOrBlank()

internal fun DayEntryEntity.isBlankEntry(): Boolean =
    originalHexId == null && feeling.isBlank() && selfRating.isNullOrBlank()
