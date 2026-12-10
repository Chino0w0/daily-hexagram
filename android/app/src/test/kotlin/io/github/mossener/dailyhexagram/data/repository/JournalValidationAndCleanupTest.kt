package io.github.mossener.dailyhexagram.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.mossener.dailyhexagram.core.PersonalGrade
import io.github.mossener.dailyhexagram.data.content.ReadingRepository
import io.github.mossener.dailyhexagram.data.local.DailyHexagramDatabase
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
class JournalValidationAndCleanupTest {
    private lateinit var database: DailyHexagramDatabase
    private lateinit var repository: DailyRepository
    private val today = LocalDate.of(2026, 12, 10)

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, DailyHexagramDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val readingRepository = ReadingRepository(context)
        repository = DailyRepository(
            database = database,
            readingRepository = readingRepository,
            randomizer = object : HexagramRandomizer {
                override fun nextHexagramId(): Int = 13
            },
            clock = Clock.fixed(Instant.parse("2026-12-10T10:00:00Z"), ZoneOffset.UTC),
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun pastDateBackJournalAllowedWithoutBackDraw() = runTest {
        val past = LocalDate.of(2026, 12, 5)
        repository.saveJournal(
            localDate = past,
            feeling = "补记十二月五日的感想",
            selfRating = PersonalGrade.GOOD,
            today = today,
        )

        val record = repository.getDay(past)
        assertNotNull(record)
        assertNull(record!!.originalHexId)
        assertNull(record.gradeAtCast)
        assertNull(record.castAt)
        assertNull(record.contentVersion)
        assertEquals("补记十二月五日的感想", record.feeling)
        assertEquals(PersonalGrade.GOOD, record.selfRating)
    }

    @Test
    fun futureDateIsRejected() {
        val tomorrow = LocalDate.of(2026, 12, 11)
        assertThrows(IllegalArgumentException::class.java) {
            kotlinx.coroutines.runBlocking {
                repository.saveJournal(
                    localDate = tomorrow,
                    feeling = "未来笔记",
                    selfRating = PersonalGrade.GOOD,
                    today = today,
                )
            }
        }
    }

    @Test
    fun feelingIsClampedTo2000Characters() = runTest {
        val oversized = "易".repeat(2500)
        repository.saveJournal(
            localDate = today,
            feeling = oversized,
            selfRating = PersonalGrade.SMALL_GOOD,
            today = today,
        )

        val saved = repository.getDay(today)
        assertNotNull(saved)
        assertEquals(2000, saved!!.feeling.length)
        assertEquals(PersonalGrade.SMALL_GOOD, saved.selfRating)
    }

    @Test
    fun blankUncastEntryIsDeletedWhileCastEntryPreservesCastMetadata() = runTest {
        val past = LocalDate.of(2026, 12, 3)
        repository.saveJournal(
            localDate = past,
            feeling = "先写一句",
            selfRating = PersonalGrade.BAD,
            today = today,
        )
        assertNotNull(repository.getDay(past))

        // Clearing both feeling and selfRating on an uncast date removes the row completely.
        repository.saveJournal(
            localDate = past,
            feeling = "   ",
            selfRating = PersonalGrade.UNRATED,
            today = today,
        )
        assertNull(repository.getDay(past))

        // On a cast date, clearing journal keeps the cast hexagram & metadata intact.
        val cast = repository.drawToday(today)
        repository.saveJournal(
            localDate = today,
            feeling = "写了又删",
            selfRating = PersonalGrade.GOOD,
            today = today,
        )
        repository.saveJournal(
            localDate = today,
            feeling = "",
            selfRating = null,
            today = today,
        )

        val afterClear = repository.getDay(today)
        assertNotNull(afterClear)
        assertEquals(cast.originalHexId, afterClear!!.originalHexId)
        assertEquals(cast.gradeAtCast, afterClear.gradeAtCast)
        assertEquals(cast.castAt, afterClear.castAt)
        assertEquals(cast.contentVersion, afterClear.contentVersion)
        assertEquals("", afterClear.feeling)
        assertNull(afterClear.selfRating)
    }
}
