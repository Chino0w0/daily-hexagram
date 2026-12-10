package io.github.mossener.dailyhexagram.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.InputStream

object ContentBundleParser {
    private val json = Json {
        ignoreUnknownKeys = false
    }

    @Serializable
    private data class BundleDto(
        val contentVersion: String,
        val license: LicenseDto,
        val hexagrams: List<HexagramEntryDto>,
    )

    @Serializable
    private data class LicenseDto(
        val name: String,
        val url: String,
        val source: String,
        val sourceUrl: String,
    )

    @Serializable
    private data class HexagramEntryDto(
        val id: Int,
        val name: String,
        val title: String,
        val upper: String,
        val lower: String,
        val bits: String,
        val gua: String,
        val tuan: String,
        val xiang: String,
        val guaNote: String,
        val xiangNote: String,
        val heluoTag: String,
        val heluoText: String,
        val heluoSource: String,
        val calendarTag: String,
        val summary: String,
        val yaoci: List<String>,
        val yong: String? = null,
        val sourceUrl: String,
        val heluoUrl: String,
        val heluoGradeUrl: String,
    )

    fun parse(inputStream: InputStream): ContentBundle =
        parse(inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() })

    fun parse(jsonText: String): ContentBundle {
        val dto = json.decodeFromString<BundleDto>(jsonText)
        require(dto.hexagrams.size == 64) {
            "Expected 64 hexagrams in content bundle, got ${dto.hexagrams.size}"
        }

        val hexagrams = ArrayList<Hexagram>(64)
        val readings = ArrayList<Reading>(64)

        dto.hexagrams.forEachIndexed { idx, entry ->
            val expectedId = idx + 1
            require(entry.id == expectedId) {
                "Expected hexagram id $expectedId at index $idx, got ${entry.id}"
            }
            val canonical = requireNotNull(HexagramEngine.get(entry.id)) {
                "Invalid hexagram id: ${entry.id}"
            }
            val upper = Trigram.fromChineseName(entry.upper)
            val lower = Trigram.fromChineseName(entry.lower)
            require(
                entry.name == canonical.name &&
                    entry.title == canonical.title &&
                    upper == canonical.upper &&
                    lower == canonical.lower &&
                    entry.bits == canonical.bits,
            ) {
                "Content entry #${entry.id} mismatches canonical HexagramEngine metadata"
            }

            require(entry.yaoci.size == 6) {
                "Expected 6 yaoci lines for hexagram #${entry.id}, got ${entry.yaoci.size}"
            }
            if (entry.id == 1 || entry.id == 2) {
                require(!entry.yong.isNullOrBlank()) {
                    "Expected yong text for hexagram #${entry.id}"
                }
            } else {
                require(entry.yong == null) {
                    "Unexpected yong text on hexagram #${entry.id}"
                }
            }

            val heluoGrade = HeluoGrade.fromLabel(entry.heluoTag)
            val calendarGrade = CalendarGrade.fromLabel(entry.calendarTag)
            require(heluoGrade.toCalendarGrade() == calendarGrade) {
                "Calendar tag ${entry.calendarTag} mismatches heluoTag ${entry.heluoTag} on #${entry.id}"
            }

            hexagrams += Hexagram(
                id = entry.id,
                name = entry.name,
                title = entry.title,
                upper = upper,
                lower = lower,
                bits = entry.bits,
            )

            readings += Reading(
                id = entry.id,
                gua = entry.gua,
                tuan = entry.tuan,
                xiang = entry.xiang,
                guaNote = entry.guaNote,
                xiangNote = entry.xiangNote,
                heluoTag = heluoGrade,
                heluoText = entry.heluoText,
                heluoSource = entry.heluoSource,
                calendarTag = calendarGrade,
                summary = entry.summary,
                yaoci = entry.yaoci.mapIndexed { lineIdx, lineText ->
                    LineText(
                        hexId = entry.id,
                        position = lineIdx + 1,
                        text = lineText,
                    )
                },
                yong = entry.yong,
                sourceUrl = entry.sourceUrl,
                heluoUrl = entry.heluoUrl,
                heluoGradeUrl = entry.heluoGradeUrl,
            )
        }

        return ContentBundle(
            contentVersion = dto.contentVersion,
            license = ContentLicense(
                name = dto.license.name,
                url = dto.license.url,
                source = dto.license.source,
                sourceUrl = dto.license.sourceUrl,
            ),
            hexagrams = hexagrams,
            readings = readings,
        )
    }
}
