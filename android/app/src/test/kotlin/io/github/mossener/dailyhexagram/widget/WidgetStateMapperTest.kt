package io.github.mossener.dailyhexagram.widget

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.github.mossener.dailyhexagram.core.CalendarGrade
import io.github.mossener.dailyhexagram.data.content.ReadingRepository
import io.github.mossener.dailyhexagram.data.local.DayEntryEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
class WidgetStateMapperTest {
    private lateinit var readingRepository: ReadingRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        readingRepository = ReadingRepository(context)
    }

    @Test
    fun mapsNullOrUncastEntryToUncastState() {
        val date = LocalDate.of(2026, 12, 10)

        val fromNull = WidgetStateMapper.map(date, null, readingRepository)
        assertTrue(fromNull is DailyHexagramWidgetState.Uncast)
        assertEquals("2026年12月10日 · 星期四", fromNull.dateLabel)

        val journalOnly = DayEntryEntity(
            localDate = "2026-12-10",
            originalHexId = null,
            feeling = "尚未起卦，先写几句随笔",
        )
        val fromJournalOnly = WidgetStateMapper.map(date, journalOnly, readingRepository)
        assertTrue(fromJournalOnly is DailyHexagramWidgetState.Uncast)
        assertEquals("2026年12月10日 · 星期四", fromJournalOnly.dateLabel)
    }

    @Test
    fun mapsCastEntryWithTopToBottomLineOrderAndSummary() {
        val date = LocalDate.of(2026, 12, 10)
        // Hexagram #11 (地天泰): lower=乾("111"), upper=坤("000") -> bits="111000"
        // Top-to-bottom (5 downTo 0): upper 坤 (false, false, false), lower 乾 (true, true, true)
        val entry = DayEntryEntity(
            localDate = "2026-12-10",
            originalHexId = 11,
            gradeAtCast = "吉",
        )

        val state = WidgetStateMapper.map(date, entry, readingRepository)
            as DailyHexagramWidgetState.Cast

        assertEquals("2026年12月10日 · 星期四", state.dateLabel)
        assertEquals("地天泰", state.hexTitle)
        assertEquals("111000", state.bits)
        assertEquals(listOf(false, false, false, true, true, true), state.linesTopToBottom)
        assertEquals(CalendarGrade.GOOD, state.calendarGrade)
        assertEquals(readingRepository.readingOf(11)!!.summary, state.summary)
        assertTrue(state.summary.isNotBlank())
    }

    @Test
    fun preservesAllThreeCalendarGradeTiersAndFallsBackWhenGradeAtCastNull() {
        val date = LocalDate.of(2026, 12, 11)
        val tiers = listOf(
            CalendarGrade.GOOD to "吉",
            CalendarGrade.SMALL_GOOD to "小吉",
            CalendarGrade.BAD to "凶",
        )

        for ((expectedGrade, label) in tiers) {
            val state = WidgetStateMapper.map(
                date = date,
                entry = DayEntryEntity(
                    localDate = date.toString(),
                    originalHexId = 13,
                    gradeAtCast = label,
                ),
                readingRepository = readingRepository,
            ) as DailyHexagramWidgetState.Cast
            assertEquals(expectedGrade, state.calendarGrade)
            assertEquals(label, state.calendarGrade.label)
        }

        val fallbackState = WidgetStateMapper.map(
            date = date,
            entry = DayEntryEntity(
                localDate = date.toString(),
                originalHexId = 13,
                gradeAtCast = null,
            ),
            readingRepository = readingRepository,
        ) as DailyHexagramWidgetState.Cast
        assertEquals(readingRepository.readingOf(13)!!.calendarTag, fallbackState.calendarGrade)
    }
}
