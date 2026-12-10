package io.github.mossener.dailyhexagram.data.backup

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.mossener.dailyhexagram.data.content.ReadingRepository
import io.github.mossener.dailyhexagram.data.local.DailyHexagramDatabase
import io.github.mossener.dailyhexagram.data.local.DayEntryDao
import io.github.mossener.dailyhexagram.data.local.DayEntryEntity
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
class BackupRepositoryConflictTest {
    private lateinit var database: DailyHexagramDatabase
    private lateinit var dao: DayEntryDao
    private lateinit var backupRepository: BackupRepository
    private val serializer = BackupSerializer()
    private val fixedInstant = Instant.parse("2026-12-10T12:00:00Z")

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, DailyHexagramDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.dayEntryDao()
        backupRepository = BackupRepository(
            database = database,
            dao = dao,
            readingRepository = ReadingRepository(context),
            clock = Clock.fixed(fixedInstant, ZoneOffset.UTC),
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun inspectBackupReportsNewConflictAndBlankCounts() = runTest {
        dao.upsert(
            DayEntryEntity(
                localDate = "2026-12-10",
                originalHexId = 13,
                gradeAtCast = "吉",
                feeling = "本地已有记录",
                updatedAt = "2026-12-10T08:00:00Z",
            ),
        )

        val backupJson = serializer.encode(
            entries = listOf(
                BackupDayEntry(localDate = "2026-12-08", originalHexId = 1, gradeAtCast = "吉"),
                BackupDayEntry(localDate = "2026-12-09"), // blank -> skippedBlank
                BackupDayEntry(localDate = "2026-12-10", originalHexId = 2, gradeAtCast = "小吉", feeling = "备份手记"),
            ),
            exportedAt = fixedInstant,
            contentVersion = "v1",
            appVersion = "0.1.0",
        )

        val inspect = backupRepository.inspectBackup(backupJson)
        assertEquals(3, inspect.total)
        assertEquals(1, inspect.newDays)
        assertEquals(1, inspect.conflictDays)
        assertEquals(1, inspect.skippedBlank)
    }

    @Test
    fun mergeKeepExistingPreservesCastAndNonBlankNotesWhileFillingBlanksAndNewDays() = runTest {
        // 12-09: local has cast hex #13, blank feeling and null selfRating
        dao.upsert(
            DayEntryEntity(
                localDate = "2026-12-09",
                originalHexId = 13,
                gradeAtCast = "吉",
                castAt = "2026-12-09T08:00:00Z",
                contentVersion = "v1",
                feeling = "",
                selfRating = null,
                updatedAt = "2026-12-09T08:00:00Z",
            ),
        )
        // 12-10: local has cast hex #1 and non-blank feeling + selfRating
        dao.upsert(
            DayEntryEntity(
                localDate = "2026-12-10",
                originalHexId = 1,
                gradeAtCast = "吉",
                castAt = "2026-12-10T08:00:00Z",
                contentVersion = "v1",
                feeling = "保留本地手记",
                selfRating = "小吉",
                updatedAt = "2026-12-10T09:00:00Z",
            ),
        )

        val backupJson = serializer.encode(
            entries = listOf(
                // Missing day -> inserted
                BackupDayEntry(
                    localDate = "2026-12-08",
                    originalHexId = 14,
                    gradeAtCast = "吉",
                    castAt = "2026-12-08T08:00:00Z",
                    contentVersion = "v1",
                    feeling = "新增十二月八日",
                    selfRating = "吉",
                    updatedAt = "2026-12-08T20:00:00Z",
                ),
                // Conflict on 12-09: backup tries different hexId=2, should keep #13 but fill feeling & selfRating
                BackupDayEntry(
                    localDate = "2026-12-09",
                    originalHexId = 2,
                    gradeAtCast = "凶",
                    castAt = "2026-12-09T09:00:00Z",
                    contentVersion = "v1",
                    feeling = "补缺手记",
                    selfRating = "平",
                    updatedAt = "2026-12-09T20:00:00Z",
                ),
                // Conflict on 12-10: local already has hex #1, feeling, selfRating -> nothing overwritten
                BackupDayEntry(
                    localDate = "2026-12-10",
                    originalHexId = 64,
                    gradeAtCast = "凶",
                    feeling = "不应覆盖本地",
                    selfRating = "凶",
                    updatedAt = "2026-12-10T20:00:00Z",
                ),
            ),
            exportedAt = fixedInstant,
            contentVersion = "v1",
            appVersion = "0.1.0",
        )

        val result = backupRepository.importBackup(backupJson, ImportConflictMode.MERGE_KEEP_EXISTING)
        assertEquals(1, result.insertedCount)
        assertEquals(1, result.mergedCount)
        assertEquals(0, result.overwrittenCount)
        assertEquals(1, result.skippedCount)

        val dec08 = dao.getByDate("2026-12-08")
        assertNotNull(dec08)
        assertEquals(14, dec08!!.originalHexId)
        assertEquals("新增十二月八日", dec08.feeling)

        val dec09 = dao.getByDate("2026-12-09")!!
        assertEquals(13, dec09.originalHexId)
        assertEquals("吉", dec09.gradeAtCast)
        assertEquals("补缺手记", dec09.feeling)
        assertEquals("平", dec09.selfRating)

        val dec10 = dao.getByDate("2026-12-10")!!
        assertEquals(1, dec10.originalHexId)
        assertEquals("保留本地手记", dec10.feeling)
        assertEquals("小吉", dec10.selfRating)
    }

    @Test
    fun overwriteConflictsReplacesExistingEntriesInSingleTransaction() = runTest {
        dao.upsert(
            DayEntryEntity(
                localDate = "2026-12-10",
                originalHexId = 1,
                gradeAtCast = "吉",
                feeling = "旧手记",
                selfRating = "吉",
                updatedAt = "2026-12-10T09:00:00Z",
            ),
        )

        val backupJson = serializer.encode(
            entries = listOf(
                BackupDayEntry(
                    localDate = "2026-12-10",
                    originalHexId = 64,
                    gradeAtCast = "小吉",
                    castAt = "2026-12-10T08:00:00Z",
                    contentVersion = "v1",
                    feeling = "覆盖后的手记",
                    selfRating = "平",
                    updatedAt = "2026-12-10T21:00:00Z",
                ),
                BackupDayEntry(
                    localDate = "2026-12-11",
                    originalHexId = 13,
                    gradeAtCast = "吉",
                    feeling = "新增一天",
                ),
            ),
            exportedAt = fixedInstant,
            contentVersion = "v1",
            appVersion = "0.1.0",
        )

        val result = backupRepository.importBackup(backupJson, ImportConflictMode.OVERWRITE_CONFLICTS)
        assertEquals(1, result.insertedCount)
        assertEquals(0, result.mergedCount)
        assertEquals(1, result.overwrittenCount)

        val dec10 = dao.getByDate("2026-12-10")!!
        assertEquals(64, dec10.originalHexId)
        assertEquals("小吉", dec10.gradeAtCast)
        assertEquals("覆盖后的手记", dec10.feeling)
        assertEquals("平", dec10.selfRating)
    }

    @Test
    fun invalidBackupLeavesDatabaseUntouched() = runTest {
        dao.upsert(DayEntryEntity(localDate = "2026-12-10", originalHexId = 13, gradeAtCast = "吉", feeling = "原有"))
        assertThrows(BackupValidationException::class.java) {
            kotlinx.coroutines.runBlocking {
                backupRepository.importBackup("{invalid json", ImportConflictMode.OVERWRITE_CONFLICTS)
            }
        }
        val all = dao.getAllOrdered()
        assertEquals(1, all.size)
        assertEquals("原有", all[0].feeling)
    }
}
