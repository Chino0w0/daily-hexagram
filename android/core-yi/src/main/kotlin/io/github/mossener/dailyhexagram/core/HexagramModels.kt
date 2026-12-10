package io.github.mossener.dailyhexagram.core

data class Hexagram(
    val id: Int,
    val name: String,
    val title: String,
    val upper: Trigram,
    val lower: Trigram,
    val bits: String,
)

enum class RelationKind(val displayName: String) {
    HU("互卦"),
    ZONG("综卦"),
    CUO("错卦"),
}

data class RelatedHexagrams(
    val hu: Hexagram,
    val zong: Hexagram,
    val cuo: Hexagram,
)

enum class HeluoGrade(val label: String) {
    GOOD("吉"),
    SMALL_GOOD("小吉"),
    SMALL_BAD("小凶"),
    BAD("凶"),
    ;

    fun toCalendarGrade(): CalendarGrade = when (this) {
        GOOD -> CalendarGrade.GOOD
        SMALL_GOOD -> CalendarGrade.SMALL_GOOD
        SMALL_BAD, BAD -> CalendarGrade.BAD
    }

    companion object {
        private val byLabel = entries.associateBy { it.label }

        fun fromLabel(label: String): HeluoGrade =
            requireNotNull(byLabel[label]) { "Unknown heluoTag: $label" }
    }
}

enum class CalendarGrade(val label: String) {
    GOOD("吉"),
    SMALL_GOOD("小吉"),
    BAD("凶"),
    ;

    companion object {
        private val byLabel = entries.associateBy { it.label }

        fun fromLabel(label: String): CalendarGrade =
            requireNotNull(byLabel[label]) { "Unknown calendarTag: $label" }
    }
}

enum class PersonalGrade(val label: String) {
    UNRATED("未评"),
    GOOD("吉"),
    SMALL_GOOD("小吉"),
    NEUTRAL("平"),
    BAD("凶"),
    ;

    fun toStorageValue(): String = if (this == UNRATED) "" else label

    companion object {
        private val byLabel = entries.associateBy { it.label }

        fun fromStorageValue(value: String?): PersonalGrade = when {
            value.isNullOrBlank() || value == UNRATED.label -> UNRATED
            else -> byLabel[value] ?: UNRATED
        }
    }
}

data class LineText(
    val hexId: Int,
    val position: Int,
    val text: String,
)

data class Reading(
    val id: Int,
    val gua: String,
    val tuan: String,
    val xiang: String,
    val guaNote: String,
    val xiangNote: String,
    val heluoTag: HeluoGrade,
    val heluoText: String,
    val heluoSource: String,
    val calendarTag: CalendarGrade,
    val summary: String,
    val yaoci: List<LineText>,
    val yong: String? = null,
    val sourceUrl: String,
    val heluoUrl: String,
    val heluoGradeUrl: String,
)

data class ContentLicense(
    val name: String,
    val url: String,
    val source: String,
    val sourceUrl: String,
)

class ContentBundle(
    val contentVersion: String,
    val license: ContentLicense,
    val hexagrams: List<Hexagram>,
    val readings: List<Reading>,
) {
    private val hexagramsById: Map<Int, Hexagram> = hexagrams.associateBy { it.id }
    private val hexagramsByBits: Map<String, Hexagram> = hexagrams.associateBy { it.bits }
    private val readingsById: Map<Int, Reading> = readings.associateBy { it.id }

    fun hexagram(id: Int): Hexagram? = hexagramsById[id]

    fun hexagramByBits(bits: String): Hexagram? = hexagramsByBits[bits]

    fun reading(id: Int): Reading? = readingsById[id]
}
