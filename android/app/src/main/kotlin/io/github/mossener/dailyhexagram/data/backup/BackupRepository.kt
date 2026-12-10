package io.github.mossener.dailyhexagram.data.backup

import androidx.room.withTransaction
import io.github.mossener.dailyhexagram.data.content.ReadingRepository
import io.github.mossener.dailyhexagram.data.local.DailyHexagramDatabase
import io.github.mossener.dailyhexagram.data.local.DayEntryDao
import io.github.mossener.dailyhexagram.data.local.DayEntryEntity
import io.github.mossener.dailyhexagram.data.repository.toSnapshot
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock

/**
 * Coordinates local JSON backup export/import and Markdown journal export over Room storage.
 */
class BackupRepository(
    private val database: DailyHexagramDatabase,
    private val dao: DayEntryDao = database.dayEntryDao(),
    private val readingRepository: ReadingRepository,
    private val appVersion: String = DEFAULT_APP_VERSION,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val serializer: BackupSerializer = BackupSerializer(),
) {
    private val ioMutex = Mutex()

    suspend fun prepareJsonExport(): ByteArray {
        val entries = dao.getAllOrdered()
            .filterNot { it.isBlankEntry() }
            .map { it.toBackupEntry() }
        val json = serializer.encode(
            entries = entries,
            exportedAt = clock.instant(),
            contentVersion = readingRepository.bundle.contentVersion,
            appVersion = appVersion,
        )
        return BackupJsonFile.prepare(json)
    }

    suspend fun exportMarkdown(): String {
        val snapshots = dao.getAllOrdered().map { it.toSnapshot() }
        return MarkdownJournalExporter.export(
            entries = snapshots,
            hexagramLookup = readingRepository::hexagramOf,
            exportedAt = clock.instant(),
        )
    }

    suspend fun inspectBackup(rawJson: String): BackupInspectResult {
        val envelope = serializer.decodeAndValidate(rawJson)
        val existingByDate = dao.getAllOrdered().associateBy { it.localDate }

        var newDays = 0
        var conflictDays = 0
        var skippedBlank = 0

        envelope.entries.forEach { entry ->
            if (entry.isBlankEntry()) {
                skippedBlank++
            } else {
                val existing = existingByDate[entry.localDate]
                if (existing == null || existing.isBlankEntry()) {
                    newDays++
                } else {
                    conflictDays++
                }
            }
        }

        return BackupInspectResult(
            envelope = envelope,
            total = envelope.entries.size,
            newDays = newDays,
            conflictDays = conflictDays,
            skippedBlank = skippedBlank,
        )
    }

    suspend fun importBackup(
        rawJson: String,
        mode: ImportConflictMode = ImportConflictMode.MERGE_KEEP_EXISTING,
    ): BackupImportResult {
        val envelope = serializer.decodeAndValidate(rawJson)
        val nowIso = clock.instant().toString()

        return ioMutex.withLock {
            database.withTransaction {
                var insertedCount = 0
                var mergedCount = 0
                var overwrittenCount = 0
                var skippedCount = 0
                val toUpsert = mutableListOf<DayEntryEntity>()

                for (incoming in envelope.entries) {
                    if (incoming.isBlankEntry()) {
                        skippedCount++
                        continue
                    }

                    val existing = dao.getByDate(incoming.localDate)
                    if (existing == null || existing.isBlankEntry()) {
                        toUpsert.add(incoming.toNewEntity(nowIso))
                        insertedCount++
                    } else {
                        when (mode) {
                            ImportConflictMode.OVERWRITE_CONFLICTS -> {
                                toUpsert.add(incoming.toNewEntity(nowIso))
                                overwrittenCount++
                            }

                            ImportConflictMode.MERGE_KEEP_EXISTING -> {
                                val merged = mergeKeepExisting(existing, incoming, nowIso)
                                if (merged != existing) {
                                    toUpsert.add(merged)
                                    mergedCount++
                                } else {
                                    skippedCount++
                                }
                            }
                        }
                    }
                }

                if (toUpsert.isNotEmpty()) {
                    dao.upsertAll(toUpsert)
                }

                BackupImportResult(
                    insertedCount = insertedCount,
                    mergedCount = mergedCount,
                    overwrittenCount = overwrittenCount,
                    skippedCount = skippedCount,
                )
            }
        }
    }

    private fun BackupDayEntry.toNewEntity(fallbackUpdatedAt: String): DayEntryEntity {
        val resolvedGrade = gradeAtCast ?: originalHexId?.let { readingRepository.calendarGradeOf(it)?.label }
        return DayEntryEntity(
            localDate = localDate,
            originalHexId = originalHexId,
            gradeAtCast = resolvedGrade,
            castAt = castAt,
            contentVersion = contentVersion,
            feeling = feeling,
            selfRating = selfRating,
            updatedAt = updatedAt.ifBlank { fallbackUpdatedAt },
        )
    }

    private fun mergeKeepExisting(
        existing: DayEntryEntity,
        incoming: BackupDayEntry,
        nowIso: String,
    ): DayEntryEntity {
        val keepExistingCast = existing.originalHexId != null
        val nextHexId = if (keepExistingCast) existing.originalHexId else incoming.originalHexId
        val nextGradeAtCast = if (keepExistingCast) {
            existing.gradeAtCast
        } else {
            incoming.gradeAtCast ?: incoming.originalHexId?.let { readingRepository.calendarGradeOf(it)?.label }
        }
        val nextCastAt = if (keepExistingCast) existing.castAt else incoming.castAt
        val nextContentVersion = if (keepExistingCast) existing.contentVersion else incoming.contentVersion

        val nextFeeling = if (existing.feeling.isNotBlank()) existing.feeling else incoming.feeling
        val nextSelfRating = if (!existing.selfRating.isNullOrBlank()) existing.selfRating else incoming.selfRating

        val changed = nextHexId != existing.originalHexId ||
            nextGradeAtCast != existing.gradeAtCast ||
            nextCastAt != existing.castAt ||
            nextContentVersion != existing.contentVersion ||
            nextFeeling != existing.feeling ||
            nextSelfRating != existing.selfRating

        if (!changed) return existing

        return DayEntryEntity(
            localDate = existing.localDate,
            originalHexId = nextHexId,
            gradeAtCast = nextGradeAtCast,
            castAt = nextCastAt,
            contentVersion = nextContentVersion,
            feeling = nextFeeling,
            selfRating = nextSelfRating,
            updatedAt = nowIso,
        )
    }

    companion object {
        const val DEFAULT_APP_VERSION = "1.1.0"
    }
}
