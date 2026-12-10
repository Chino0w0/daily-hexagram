package io.github.mossener.dailyhexagram.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.mossener.dailyhexagram.core.HeluoGrade
import io.github.mossener.dailyhexagram.core.PersonalGrade
import io.github.mossener.dailyhexagram.data.content.ReadingRepository
import io.github.mossener.dailyhexagram.data.local.DailyHexagramDatabase
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
class DailyRepositoryConcurrencyTest {
    private lateinit var database: DailyHexagramDatabase
    private lateinit var readingRepository: ReadingRepository
    private val fixedClock: Clock = Clock.fixed(Instant.parse("2026-12-10T09:00:00Z"), ZoneOffset.UTC)

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, DailyHexagramDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        readingRepository = ReadingRepository(context)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun tenConcurrentDrawTodayCallsProduceSingleHexagram() = runTest {
        val drawCalls = AtomicInteger(0)
        val sequenceIds = listOf(13, 1, 2, 7, 14, 30, 33, 44, 63, 64)
        val randomizer = object : HexagramRandomizer {
            override fun nextHexagramId(): Int {
                val index = drawCalls.getAndIncrement()
                return sequenceIds[index % sequenceIds.size]
            }
        }
        val repo = DailyRepository(
            database = database,
            readingRepository = readingRepository,
            randomizer = randomizer,
            clock = fixedClock,
        )
        val today = LocalDate.of(2026, 12, 10)

        val results = (1..10).map {
            async(Dispatchers.Default) {
                repo.drawToday(today)
            }
        }.awaitAll()

        assertEquals(1, drawCalls.get())
        val first = results.first()
        assertEquals(13, first.originalHexId)
        assertEquals("吉", first.gradeAtCast)
        assertEquals("v1-2026-12-10", first.contentVersion)
        assertEquals("2026-12-10T09:00:00Z", first.castAt)
        results.forEach { snapshot ->
            assertEquals(first, snapshot)
        }
        assertEquals(1, repo.getAllRecords().size)
    }

    @Test
    fun preJournalBeforeDrawTodayPreservesFeelingAndSelfRating() = runTest {
        // Find a hexagram whose 4-tier heluoTag is 小凶 so we also verify 3-tier calendar folding -> 凶.
        val smallBadReading = readingRepository.bundle.readings.first { it.heluoTag == HeluoGrade.SMALL_BAD }
        val repo = DailyRepository(
            database = database,
            readingRepository = readingRepository,
            randomizer = object : HexagramRandomizer {
                override fun nextHexagramId(): Int = smallBadReading.id
            },
            clock = fixedClock,
        )
        val today = LocalDate.of(2026, 12, 10)

        repo.saveJournal(
            localDate = today,
            feeling = "早上开会前先写下感受",
            selfRating = PersonalGrade.NEUTRAL,
            today = today,
        )

        val drawn = repo.drawToday(today)
        assertEquals(smallBadReading.id, drawn.originalHexId)
        assertEquals("凶", drawn.gradeAtCast)
        assertNotNull(drawn.castAt)
        assertEquals("v1-2026-12-10", drawn.contentVersion)
        assertEquals("早上开会前先写下感受", drawn.feeling)
        assertEquals(PersonalGrade.NEUTRAL, drawn.selfRating)
        assertEquals(PersonalGrade.NEUTRAL, drawn.personalGrade)
    }
}
