package io.github.mossener.dailyhexagram.data.backup

import io.github.mossener.dailyhexagram.core.PersonalGrade
import io.github.mossener.dailyhexagram.ui.navigation.DayRecordSnapshot
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownExporterTest {

    @Test
    fun emptyEntriesRenderValidOfflineHeaderAndEmptyNote() {
        val md = MarkdownJournalExporter.export(emptyList())
        assertTrue(md.contains("# 一日一卦 · 个人手记归档"))
        assertTrue(md.contains("暂无可导出的卦象或手记记录"))
        assertFalse(md.contains("## "))
    }

    @Test
    fun groupsByMonthInChronologicalOrderAndHandlesPartialEntries() {
        val entries = listOf(
            // Deliberately out of order
            DayRecordSnapshot(
                localDate = "2026-12-10",
                originalHexId = 13,
                gradeAtCast = "吉",
                feeling = "第一行感想\n第二行感想",
                selfRating = PersonalGrade.GOOD,
            ),
            DayRecordSnapshot(
                localDate = "2026-01-15",
                originalHexId = null,
                gradeAtCast = null,
                feeling = "只写了手记，未起卦。",
                selfRating = PersonalGrade.NEUTRAL,
            ),
            DayRecordSnapshot(
                localDate = "2026-12-01",
                originalHexId = 1,
                gradeAtCast = "吉",
                feeling = "",
                selfRating = null,
            ),
            // Completely blank entry should be omitted
            DayRecordSnapshot(
                localDate = "2026-12-02",
                originalHexId = null,
                feeling = "   ",
                selfRating = PersonalGrade.UNRATED,
            ),
        )

        val md = MarkdownJournalExporter.export(entries)

        val janHeadingIdx = md.indexOf("## 2026年1月")
        val decHeadingIdx = md.indexOf("## 2026年12月")
        val dec01Idx = md.indexOf("### 2026-12-01")
        val dec10Idx = md.indexOf("### 2026-12-10")

        assertTrue("Expected Jan heading", janHeadingIdx >= 0)
        assertTrue("Expected Dec heading after Jan", decHeadingIdx > janHeadingIdx)
        assertTrue("Expected 2026-12-01 before 2026-12-10", dec01Idx in (decHeadingIdx + 1) until dec10Idx)

        assertTrue(md.contains("未起卦（仅手记）"))
        assertTrue(md.contains("乾为天（日签：吉）"))
        assertTrue(md.contains("天火同人（日签：吉）"))
        assertTrue(md.contains("- **个人自评**：吉"))
        assertTrue(md.contains("- **个人自评**：平"))
        assertTrue(md.contains("- **个人自评**：未评"))
        assertTrue(md.contains("> 第一行感想\n> 第二行感想"))
        assertFalse(md.contains("2026-12-02"))
    }
}
