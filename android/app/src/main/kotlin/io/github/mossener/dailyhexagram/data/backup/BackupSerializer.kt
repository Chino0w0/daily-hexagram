package io.github.mossener.dailyhexagram.data.backup

import io.github.mossener.dailyhexagram.data.repository.DailyRepository
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeParseException

/**
 * Serializes and strictly validates schema v1 JSON backups with SHA-256 integrity checks.
 */
class BackupSerializer {

    private val prettyJson = Json {
        encodeDefaults = true
        prettyPrint = true
        ignoreUnknownKeys = false
    }

    private val canonicalJson = Json {
        encodeDefaults = true
        prettyPrint = false
        ignoreUnknownKeys = false
    }

    fun encode(
        entries: List<BackupDayEntry>,
        exportedAt: Instant,
        contentVersion: String,
        appVersion: String,
    ): String {
        val orderedEntries = entries.sortedBy { it.localDate }
        orderedEntries.forEachIndexed { index, entry ->
            validateEntry(entry, index)
        }
        val checksum = computeEntriesChecksum(orderedEntries)
        val envelope = BackupEnvelope(
            schemaVersion = SCHEMA_VERSION,
            exportedAt = exportedAt.toString(),
            contentVersion = contentVersion,
            appVersion = appVersion,
            checksumSha256 = checksum,
            entries = orderedEntries,
        )
        return prettyJson.encodeToString(BackupEnvelope.serializer(), envelope)
    }

    fun decodeAndValidate(rawJson: String): BackupEnvelope {
        if (rawJson.isBlank()) {
            throw BackupValidationException("备份文件为空")
        }

        val envelope = try {
            prettyJson.decodeFromString(BackupEnvelope.serializer(), rawJson)
        } catch (e: SerializationException) {
            throw BackupValidationException("备份文件 JSON 格式无效：${e.message}", e)
        } catch (e: IllegalArgumentException) {
            throw BackupValidationException("备份文件结构无效：${e.message}", e)
        }

        if (envelope.schemaVersion != SCHEMA_VERSION) {
            throw BackupValidationException("不支持的备份版本：v${envelope.schemaVersion}")
        }

        if (envelope.checksumSha256.isBlank() || !HEX_SHA256_REGEX.matches(envelope.checksumSha256)) {
            throw BackupValidationException("备份校验码缺失或格式无效")
        }

        val seenDates = HashSet<String>(envelope.entries.size)
        envelope.entries.forEachIndexed { index, entry ->
            validateEntry(entry, index)
            if (!seenDates.add(entry.localDate)) {
                throw BackupValidationException("备份中存在重复日期：${entry.localDate}")
            }
        }

        val expectedChecksum = computeEntriesChecksum(envelope.entries)
        if (!expectedChecksum.equals(envelope.checksumSha256, ignoreCase = true)) {
            throw BackupValidationException("备份校验失败（SHA-256 不匹配），文件可能已损坏或被修改")
        }

        return envelope
    }

    fun computeEntriesChecksum(entries: List<BackupDayEntry>): String {
        val canonicalPayload = canonicalJson.encodeToString(
            ListSerializer(BackupDayEntry.serializer()),
            entries.sortedBy { it.localDate },
        )
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(canonicalPayload.toByteArray(StandardCharsets.UTF_8))
        return digest.joinToString("") { byte -> "%02x".format(byte) }
    }

    private fun validateEntry(entry: BackupDayEntry, index: Int) {
        val prefix = "第 ${index + 1} 条记录"
        if (!ISO_DATE_REGEX.matches(entry.localDate)) {
            throw BackupValidationException("$prefix 日期格式无效：${entry.localDate}（应为 YYYY-MM-DD）")
        }
        try {
            LocalDate.parse(entry.localDate)
        } catch (e: DateTimeParseException) {
            throw BackupValidationException("$prefix 日期不存在：${entry.localDate}", e)
        }

        val hexId = entry.originalHexId
        if (hexId != null && hexId !in 1..64) {
            throw BackupValidationException("$prefix 卦序超出范围：$hexId（应为 1..64）")
        }

        val grade = entry.gradeAtCast
        if (grade != null && grade !in VALID_CAST_GRADES) {
            throw BackupValidationException("$prefix 日签评级无效：$grade")
        }

        val selfRating = entry.selfRating
        if (selfRating != null && selfRating !in VALID_SELF_RATINGS) {
            throw BackupValidationException("$prefix 自评等级无效：$selfRating")
        }

        if (entry.feeling.length > DailyRepository.MAX_FEELING_LENGTH) {
            throw BackupValidationException(
                "$prefix 手记长度超过 ${DailyRepository.MAX_FEELING_LENGTH} 字限制（当前 ${entry.feeling.length} 字）",
            )
        }
    }

    companion object {
        const val SCHEMA_VERSION = 1
        private val ISO_DATE_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")
        private val HEX_SHA256_REGEX = Regex("^[0-9a-fA-F]{64}$")
        private val VALID_CAST_GRADES = setOf("吉", "小吉", "凶")
        private val VALID_SELF_RATINGS = setOf("吉", "小吉", "平", "凶")
    }
}
