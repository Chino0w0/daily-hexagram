package io.github.mossener.dailyhexagram.data.local

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DailyHexagramMigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        DailyHexagramDatabase::class.java,
    )

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun setUp() {
        context.deleteDatabase(TEST_DB)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(TEST_DB)
    }

    @Test
    fun createV1SchemaInsertAndReopenIntegrity() {
        helper.createDatabase(TEST_DB, 1).use { db ->
            val castRow = ContentValues().apply {
                put("localDate", "2026-12-10")
                put("originalHexId", 13)
                put("gradeAtCast", "吉")
                put("castAt", "2026-12-10T08:00:00Z")
                put("contentVersion", "v1-2026-12-10")
                put("feeling", "同人于野，与友共事。")
                put("selfRating", "小吉")
                put("updatedAt", "2026-12-10T21:00:00Z")
            }
            val uncastJournalRow = ContentValues().apply {
                put("localDate", "2026-12-09")
                putNull("originalHexId")
                putNull("gradeAtCast")
                putNull("castAt")
                putNull("contentVersion")
                put("feeling", "未起卦，仅补记。")
                putNull("selfRating")
                put("updatedAt", "2026-12-10T09:00:00Z")
            }
            db.insert("day_entries", SQLiteDatabase.CONFLICT_ABORT, castRow)
            db.insert("day_entries", SQLiteDatabase.CONFLICT_ABORT, uncastJournalRow)
        }

        helper.runMigrationsAndValidate(TEST_DB, 1, true).close()

        val roomDb = Room.databaseBuilder(
            context,
            DailyHexagramDatabase::class.java,
            TEST_DB,
        ).build()
        try {
            val entries = runBlocking { roomDb.dayEntryDao().getAllOrdered() }
            assertEquals(2, entries.size)

            val first = entries[0]
            assertEquals("2026-12-09", first.localDate)
            assertNull(first.originalHexId)
            assertNull(first.gradeAtCast)
            assertNull(first.castAt)
            assertNull(first.contentVersion)
            assertEquals("未起卦，仅补记。", first.feeling)
            assertNull(first.selfRating)

            val second = entries[1]
            assertEquals("2026-12-10", second.localDate)
            assertEquals(13, second.originalHexId)
            assertEquals("吉", second.gradeAtCast)
            assertEquals("2026-12-10T08:00:00Z", second.castAt)
            assertEquals("v1-2026-12-10", second.contentVersion)
            assertEquals("同人于野，与友共事。", second.feeling)
            assertEquals("小吉", second.selfRating)
            assertNotNull(second.updatedAt)
        } finally {
            roomDb.close()
        }
    }

    companion object {
        private const val TEST_DB = "daily_hexagram_migration_test.db"
    }
}
