package io.github.mossener.dailyhexagram.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DayEntryDaoTest {
    private lateinit var database: DailyHexagramDatabase
    private lateinit var dao: DayEntryDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, DailyHexagramDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = database.dayEntryDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun upsertObserveAndDeleteDayEntry() = runTest {
        val date = "2026-12-10"
        assertNull(dao.getByDate(date))
        assertNull(dao.observeByDate(date).first())

        val initial = DayEntryEntity(
            localDate = date,
            originalHexId = 13,
            gradeAtCast = "吉",
            castAt = "2026-12-10T08:00:00Z",
            contentVersion = "v1-2026-12-10",
            feeling = "同人于野",
            selfRating = "吉",
            updatedAt = "2026-12-10T08:05:00Z",
        )
        dao.upsert(initial)

        val fetched = dao.getByDate(date)
        assertNotNull(fetched)
        assertEquals(initial, fetched)
        assertEquals(initial, dao.observeByDate(date).first())

        val updated = initial.copy(feeling = "补充感受", selfRating = "小吉", updatedAt = "2026-12-10T21:00:00Z")
        dao.upsert(updated)
        assertEquals(updated, dao.getByDate(date))

        dao.deleteByDate(date)
        assertNull(dao.getByDate(date))
        assertNull(dao.observeByDate(date).first())
    }

    @Test
    fun observeByMonthRangeAndOrderedQuery() = runTest {
        val nov = DayEntryEntity(localDate = "2026-11-30", feeling = "月末", updatedAt = "2026-11-30T20:00:00Z")
        val dec1 = DayEntryEntity(localDate = "2026-12-01", originalHexId = 1, gradeAtCast = "吉", updatedAt = "2026-12-01T08:00:00Z")
        val dec31 = DayEntryEntity(localDate = "2026-12-31", originalHexId = 64, gradeAtCast = "小吉", updatedAt = "2026-12-31T08:00:00Z")
        val jan1 = DayEntryEntity(localDate = "2027-01-01", originalHexId = 13, gradeAtCast = "吉", updatedAt = "2027-01-01T08:00:00Z")

        dao.upsert(jan1)
        dao.upsert(dec31)
        dao.upsert(nov)
        dao.upsert(dec1)

        val december = dao.observeByMonthRange("2026-12-01", "2026-12-31").first()
        assertEquals(listOf("2026-12-01", "2026-12-31"), december.map { it.localDate })

        val ordered = dao.getAllOrdered()
        assertEquals(
            listOf("2026-11-30", "2026-12-01", "2026-12-31", "2027-01-01"),
            ordered.map { it.localDate },
        )
    }
}
