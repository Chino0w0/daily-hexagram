package io.github.mossener.dailyhexagram.data.backup

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupJsonFileTest {
    @Test
    fun exactUtf8LimitRoundTripsButOneExtraByteFailsBothWays() {
        // Chinese exercises the difference between character and byte limits.
        val json = "卦".repeat(BackupJsonFile.MAX_BYTES / 3) + "a".repeat(BackupJsonFile.MAX_BYTES % 3)
        val bytes = BackupJsonFile.prepare(json)
        assertEquals(BackupJsonFile.MAX_BYTES, bytes.size)
        assertEquals(json, BackupJsonFile.read(ByteArrayInputStream(bytes)))
        assertThrows(BackupValidationException::class.java) { BackupJsonFile.prepare(json + "a") }
        assertThrows(BackupValidationException::class.java) {
            BackupJsonFile.read(ByteArrayInputStream(bytes.copyOf(bytes.size + 1)))
        }
    }

    @Test
    fun refusesExistingContentBeforeOpeningAWriter() {
        val original = "旧备份".toByteArray()
        val bytes = BackupJsonFile.prepare("新备份")
        var openedWriter = false
        assertThrows(IOException::class.java) {
            BackupJsonFile.writeNew(bytes, { ByteArrayInputStream(original) }) {
                openedWriter = true
                ByteArrayOutputStream()
            }
        }
        assertFalse(openedWriter)

        val emptyDestination = ByteArrayOutputStream()
        BackupJsonFile.writeNew(bytes, { ByteArrayInputStream(byteArrayOf()) }, { emptyDestination })
        assertArrayEquals(bytes, emptyDestination.toByteArray())
    }
}
