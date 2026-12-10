package io.github.mossener.dailyhexagram.data.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class BackupSerializerTest {
    private val serializer = BackupSerializer()
    private val exportedAt = Instant.parse("2026-12-10T08:30:00Z")

    @Test
    fun roundTripPreservesAllFieldsAndVerifiesChecksum() {
        val entries = listOf(
            BackupDayEntry(
                localDate = "2026-12-10",
                originalHexId = 13,
                gradeAtCast = "吉",
                castAt = "2026-12-10T08:00:00Z",
                contentVersion = "v1-2026-12-10",
                feeling = "同人于野，与友共事。",
                selfRating = "吉",
                updatedAt = "2026-12-10T21:00:00Z",
            ),
            BackupDayEntry(
                localDate = "2026-12-09",
                originalHexId = null,
                gradeAtCast = null,
                castAt = null,
                contentVersion = null,
                feeling = "未起卦，只记一事。",
                selfRating = "平",
                updatedAt = "2026-12-09T20:00:00Z",
            ),
        )

        val json = serializer.encode(
            entries = entries,
            exportedAt = exportedAt,
            contentVersion = "v1-2026-12-10",
            appVersion = "0.1.0",
        )

        val decoded = serializer.decodeAndValidate(json)
        assertEquals(1, decoded.schemaVersion)
        assertEquals(exportedAt.toString(), decoded.exportedAt)
        assertEquals("v1-2026-12-10", decoded.contentVersion)
        assertEquals("0.1.0", decoded.appVersion)
        assertEquals(2, decoded.entries.size)
        // Sorted chronologically by localDate
        assertEquals("2026-12-09", decoded.entries[0].localDate)
        assertEquals("2026-12-10", decoded.entries[1].localDate)
        assertEquals(13, decoded.entries[1].originalHexId)
        assertEquals("吉", decoded.entries[1].gradeAtCast)
        assertEquals("同人于野，与友共事。", decoded.entries[1].feeling)
    }

    @Test
    fun checksumMismatchIsRejected() {
        val json = serializer.encode(
            entries = listOf(
                BackupDayEntry(
                    localDate = "2026-12-10",
                    originalHexId = 13,
                    gradeAtCast = "吉",
                    feeling = "原始内容",
                ),
            ),
            exportedAt = exportedAt,
            contentVersion = "v1",
            appVersion = "0.1.0",
        )

        val tampered = json.replace("原始内容", "被篡改内容")
        val ex = assertThrows(BackupValidationException::class.java) {
            serializer.decodeAndValidate(tampered)
        }
        assertTrue(ex.message!!.contains("SHA-256"))
    }

    @Test
    fun invalidDateIsRejected() {
        val badDateEntry = BackupDayEntry(
            localDate = "2026-02-30",
            originalHexId = 13,
            gradeAtCast = "吉",
        )
        assertThrows(BackupValidationException::class.java) {
            serializer.encode(listOf(badDateEntry), exportedAt, "v1", "0.1.0")
        }

        val rawBadJson = buildSignedEnvelopeJson(
            entriesJson = """[{"localDate":"2026-13-01","originalHexId":13,"gradeAtCast":"吉","feeling":"","updatedAt":""}]""",
            entries = listOf(BackupDayEntry(localDate = "2026-13-01", originalHexId = 13, gradeAtCast = "吉")),
        )
        assertThrows(BackupValidationException::class.java) {
            serializer.decodeAndValidate(rawBadJson)
        }
    }

    @Test
    fun outOfBoundsHexagramId65IsRejected() {
        val oobEntry = BackupDayEntry(localDate = "2026-12-10", originalHexId = 65, gradeAtCast = "吉")
        val rawJson = buildSignedEnvelopeJson(
            entriesJson = """[{"localDate":"2026-12-10","originalHexId":65,"gradeAtCast":"吉","feeling":"","updatedAt":""}]""",
            entries = listOf(oobEntry),
        )
        val ex = assertThrows(BackupValidationException::class.java) {
            serializer.decodeAndValidate(rawJson)
        }
        assertTrue(ex.message!!.contains("65"))
    }

    @Test
    fun invalidGradesAndOversizedFeelingAreRejected() {
        val badCastGrade = BackupDayEntry(localDate = "2026-12-10", originalHexId = 1, gradeAtCast = "大吉")
        val badCastJson = buildSignedEnvelopeJson(
            entriesJson = """[{"localDate":"2026-12-10","originalHexId":1,"gradeAtCast":"大吉","feeling":"","updatedAt":""}]""",
            entries = listOf(badCastGrade),
        )
        assertThrows(BackupValidationException::class.java) {
            serializer.decodeAndValidate(badCastJson)
        }

        val badSelfRating = BackupDayEntry(localDate = "2026-12-10", selfRating = "极佳")
        val badSelfJson = buildSignedEnvelopeJson(
            entriesJson = """[{"localDate":"2026-12-10","selfRating":"极佳","feeling":"","updatedAt":""}]""",
            entries = listOf(badSelfRating),
        )
        assertThrows(BackupValidationException::class.java) {
            serializer.decodeAndValidate(badSelfJson)
        }

        val oversizedFeeling = BackupDayEntry(localDate = "2026-12-10", feeling = "易".repeat(2001))
        val oversizedJson = buildSignedEnvelopeJson(
            entriesJson = """[{"localDate":"2026-12-10","feeling":"${"易".repeat(2001)}","updatedAt":""}]""",
            entries = listOf(oversizedFeeling),
        )
        assertThrows(BackupValidationException::class.java) {
            serializer.decodeAndValidate(oversizedJson)
        }
    }

    @Test
    fun unsupportedSchemaVersionAndDuplicateDatesAreRejected() {
        val entry = BackupDayEntry(localDate = "2026-12-10", originalHexId = 13, gradeAtCast = "吉")
        val checksum = serializer.computeEntriesChecksum(listOf(entry))
        val badSchemaJson = """
            {
              "schemaVersion": 99,
              "exportedAt": "2026-12-10T08:30:00Z",
              "contentVersion": "v1",
              "appVersion": "0.1.0",
              "checksumSha256": "$checksum",
              "entries": [{"localDate":"2026-12-10","originalHexId":13,"gradeAtCast":"吉","feeling":"","updatedAt":""}]
            }
        """.trimIndent()
        assertThrows(BackupValidationException::class.java) {
            serializer.decodeAndValidate(badSchemaJson)
        }

        val dupEntries = listOf(entry, entry)
        val dupChecksum = serializer.computeEntriesChecksum(dupEntries)
        val dupJson = """
            {
              "schemaVersion": 1,
              "exportedAt": "2026-12-10T08:30:00Z",
              "contentVersion": "v1",
              "appVersion": "0.1.0",
              "checksumSha256": "$dupChecksum",
              "entries": [
                {"localDate":"2026-12-10","originalHexId":13,"gradeAtCast":"吉","feeling":"","updatedAt":""},
                {"localDate":"2026-12-10","originalHexId":13,"gradeAtCast":"吉","feeling":"","updatedAt":""}
              ]
            }
        """.trimIndent()
        assertThrows(BackupValidationException::class.java) {
            serializer.decodeAndValidate(dupJson)
        }
    }

    private fun buildSignedEnvelopeJson(
        entriesJson: String,
        entries: List<BackupDayEntry>,
    ): String {
        val checksum = serializer.computeEntriesChecksum(entries)
        return """
            {
              "schemaVersion": 1,
              "exportedAt": "2026-12-10T08:30:00Z",
              "contentVersion": "v1",
              "appVersion": "0.1.0",
              "checksumSha256": "$checksum",
              "entries": $entriesJson
            }
        """.trimIndent()
    }
}
