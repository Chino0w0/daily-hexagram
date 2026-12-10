package io.github.mossener.dailyhexagram.widget

import io.github.mossener.dailyhexagram.core.CalendarGrade
import io.github.mossener.dailyhexagram.core.ContentBundle
import io.github.mossener.dailyhexagram.core.HexagramEngine
import io.github.mossener.dailyhexagram.data.content.ReadingRepository
import io.github.mossener.dailyhexagram.data.local.DayEntryEntity
import io.github.mossener.dailyhexagram.ui.components.formatDateLabel
import java.time.LocalDate

sealed interface DailyHexagramWidgetState {
    val dateLabel: String

    data class Uncast(
        override val dateLabel: String,
    ) : DailyHexagramWidgetState

    data class Cast(
        override val dateLabel: String,
        val hexTitle: String,
        val bits: String,
        val calendarGrade: CalendarGrade,
        val summary: String,
    ) : DailyHexagramWidgetState {
        init {
            require(bits.length == 6 && bits.all { it == '0' || it == '1' }) {
                "Cast widget state requires 6-bit string, got: $bits"
            }
        }

        /**
         * Lines ordered strictly top-to-bottom (`5 downTo 0`, 上爻 down to 初爻):
         * `true` for Yang ('1'), `false` for Yin ('0').
         */
        val linesTopToBottom: List<Boolean>
            get() = (5 downTo 0).map { bits[it] == '1' }
    }
}

object WidgetStateMapper {
    fun map(
        date: LocalDate,
        entry: DayEntryEntity?,
        readingRepository: ReadingRepository,
    ): DailyHexagramWidgetState = map(
        date = date,
        entry = entry,
        bundle = readingRepository.bundle,
    )

    fun map(
        date: LocalDate,
        entry: DayEntryEntity?,
        bundle: ContentBundle,
    ): DailyHexagramWidgetState {
        val dateLabel = formatDateLabel(date)
        val hexId = entry?.originalHexId ?: return DailyHexagramWidgetState.Uncast(dateLabel = dateLabel)
        val hexagram = bundle.hexagram(hexId) ?: HexagramEngine.get(hexId)
            ?: return DailyHexagramWidgetState.Uncast(dateLabel = dateLabel)
        val reading = bundle.reading(hexId)
            ?: return DailyHexagramWidgetState.Uncast(dateLabel = dateLabel)

        val grade = entry.gradeAtCast
            ?.let { label -> runCatching { CalendarGrade.fromLabel(label) }.getOrNull() }
            ?: reading.calendarTag

        return DailyHexagramWidgetState.Cast(
            dateLabel = dateLabel,
            hexTitle = hexagram.title,
            bits = hexagram.bits,
            calendarGrade = grade,
            summary = reading.summary,
        )
    }
}
