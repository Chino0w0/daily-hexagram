package io.github.mossener.dailyhexagram.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

class ReadingsParityTest {
    private fun loadBundle(): ContentBundle {
        val propDir = System.getProperty("dailyhexagram.assetsDir")?.let(::File)
        val candidates = listOfNotNull(
            propDir?.let { File(it, "hexagrams_v1.json") },
            File("app/src/main/assets/hexagrams_v1.json"),
            File("../app/src/main/assets/hexagrams_v1.json"),
        )
        val assetFile = candidates.firstOrNull { it.isFile }
            ?: error("Could not locate hexagrams_v1.json in: ${candidates.joinToString()}")
        return assetFile.inputStream().use(ContentBundleParser::parse)
    }

    @Test
    fun `hexagrams_v1 json preserves all 64 readings, 384 yaoci, tags, and yong rules`() {
        val bundle = loadBundle()
        assertEquals("v1-2026-12-10", bundle.contentVersion)
        assertEquals("CC BY-SA 4.0", bundle.license.name)
        assertEquals((1..64).toList(), bundle.readings.map { it.id })

        val markupPattern = Regex("[<>]|mw-parser|variant-tooltip|font-size|TemplateStyles|编辑本段", RegexOption.IGNORE_CASE)
        var lineCount = 0

        for (h in HexagramEngine.list) {
            val r = requireNotNull(bundle.reading(h.id)) { "Missing reading #${h.id}" }
            assertEquals(h, bundle.hexagram(h.id))
            assertEquals(h, bundle.hexagramByBits(h.bits))

            listOf(
                r.gua,
                r.tuan,
                r.xiang,
                r.guaNote,
                r.xiangNote,
                r.heluoText,
                r.heluoSource,
                r.summary,
                r.sourceUrl,
                r.heluoUrl,
                r.heluoGradeUrl,
            ).forEach { field ->
                assertTrue(field.isNotBlank(), "${h.name} has blank text field")
            }

            assertEquals(6, r.yaoci.size, "${h.name} yaoci count")
            r.yaoci.forEachIndexed { idx, line ->
                assertEquals(h.id, line.hexId)
                assertEquals(idx + 1, line.position)
                assertTrue(line.text.trim().length > 1, "${h.name} line ${idx + 1} too short")
                lineCount++
            }

            val classics = listOf(r.gua, r.tuan, r.xiang) + r.yaoci.map { it.text } + listOf(r.yong.orEmpty())
            classics.forEach { text ->
                assertFalse(markupPattern.containsMatchIn(text), "${h.name} contains markup artifact: $text")
            }

            if (h.id <= 2) {
                assertNotNull(r.yong, "${h.name} should have yong")
            } else {
                assertNull(r.yong, "${h.name} must not have yong")
            }

            if (h.id == 13) {
                assertEquals("需求示例", r.heluoSource)
            } else {
                assertEquals("邵雍解 · 编辑转述", r.heluoSource)
            }
        }

        assertEquals(384, lineCount)

        val r1 = requireNotNull(bundle.reading(1))
        val r2 = requireNotNull(bundle.reading(2))
        val r13 = requireNotNull(bundle.reading(13))
        assertTrue(r1.yaoci[0].text.contains("潜龙"))
        assertTrue(r1.yaoci[5].text.contains("亢龙"))
        assertTrue(r1.yong.orEmpty().contains("群龙无首"))
        assertTrue(r2.yong.orEmpty().contains("利永贞"))
        assertTrue(r13.gua.contains("同人于野"))
        assertTrue(r13.yaoci[0].text.contains("同人于门"))
        assertTrue(r13.yaoci[5].text.contains("同人于郊"))
        assertEquals(CalendarGrade.GOOD, r13.calendarTag)

        val heluoCounts = bundle.readings.groupingBy { it.heluoTag }.eachCount()
        assertEquals(
            mapOf(
                HeluoGrade.GOOD to 15,
                HeluoGrade.SMALL_GOOD to 20,
                HeluoGrade.SMALL_BAD to 11,
                HeluoGrade.BAD to 18,
            ),
            heluoCounts,
        )

        val calendarCounts = bundle.readings.groupingBy { it.calendarTag }.eachCount()
        assertEquals(
            mapOf(
                CalendarGrade.GOOD to 15,
                CalendarGrade.SMALL_GOOD to 20,
                CalendarGrade.BAD to 29,
            ),
            calendarCounts,
        )

        assertEquals(64, bundle.readings.map { it.summary }.toSet().size)
    }
}
