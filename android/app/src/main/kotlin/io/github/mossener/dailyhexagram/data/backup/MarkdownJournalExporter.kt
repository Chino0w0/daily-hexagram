package io.github.mossener.dailyhexagram.data.backup

import io.github.mossener.dailyhexagram.core.Hexagram
import io.github.mossener.dailyhexagram.core.HexagramEngine
import io.github.mossener.dailyhexagram.core.PersonalGrade
import io.github.mossener.dailyhexagram.ui.navigation.DayRecordSnapshot
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

/**
 * Generates an offline chronological Markdown archive grouped by month (`## YYYY年M月`).
 */
object MarkdownJournalExporter {

    fun export(
        entries: List<DayRecordSnapshot>,
        hexagramLookup: (Int) -> Hexagram? = HexagramEngine::get,
        exportedAt: Instant? = null,
    ): String {
        val meaningfulEntries = entries
            .filter { entry ->
                entry.originalHexId != null ||
                    entry.feeling.isNotBlank() ||
                    (entry.selfRating != null && entry.selfRating != PersonalGrade.UNRATED)
            }
            .sortedBy { LocalDate.parse(it.localDate) }

        return buildString {
            appendLine("# 一日一卦 · 个人手记归档")
            if (exportedAt != null) {
                appendLine()
                appendLine("> 导出时间：$exportedAt")
            }

            if (meaningfulEntries.isEmpty()) {
                appendLine()
                appendLine("暂无可导出的卦象或手记记录。")
                return@buildString
            }

            val byMonth = meaningfulEntries.groupBy { entry ->
                YearMonth.from(LocalDate.parse(entry.localDate))
            }

            byMonth.forEach { (month, monthEntries) ->
                appendLine()
                appendLine("## ${month.year}年${month.monthValue}月")
                monthEntries.forEach { entry ->
                    appendLine()
                    appendLine("### ${entry.localDate}")

                    val hexId = entry.originalHexId
                    if (hexId != null) {
                        val hexTitle = hexagramLookup(hexId)?.title ?: "第${hexId}卦"
                        val dayTagSuffix = entry.gradeAtCast?.takeIf { it.isNotBlank() }
                            ?.let { "（日签：$it）" }
                            .orEmpty()
                        appendLine("- **当日本卦**：$hexTitle$dayTagSuffix")
                    } else {
                        appendLine("- **当日本卦**：未起卦（仅手记）")
                    }

                    val personalRating = entry.selfRating?.takeIf { it != PersonalGrade.UNRATED }
                    if (personalRating != null) {
                        appendLine("- **个人自评**：${personalRating.label}")
                    } else {
                        appendLine("- **个人自评**：未评")
                    }

                    if (entry.feeling.isNotBlank()) {
                        appendLine()
                        entry.feeling.trimEnd().lines().forEach { line ->
                            appendLine(if (line.isBlank()) ">" else "> $line")
                        }
                    }
                }
            }
        }.trimEnd() + "\n"
    }
}
