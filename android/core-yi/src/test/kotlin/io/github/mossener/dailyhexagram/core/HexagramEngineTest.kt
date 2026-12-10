package io.github.mossener.dailyhexagram.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class HexagramEngineTest {
    @Test
    fun `king wen order matches 8x8 trigram matrix`() {
        val order = listOf("111", "110", "101", "100", "011", "010", "001", "000")
        val matrix = listOf(
            listOf(1, 10, 13, 25, 44, 6, 33, 12),
            listOf(43, 58, 49, 17, 28, 47, 31, 45),
            listOf(14, 38, 30, 21, 50, 64, 56, 35),
            listOf(34, 54, 55, 51, 32, 40, 62, 16),
            listOf(9, 61, 37, 42, 57, 59, 53, 20),
            listOf(5, 60, 63, 3, 48, 29, 39, 8),
            listOf(26, 41, 22, 27, 18, 4, 52, 23),
            listOf(11, 19, 36, 24, 46, 7, 15, 2),
        )

        assertEquals(64, HexagramEngine.list.size)
        assertEquals(64, HexagramEngine.list.map { it.bits }.toSet().size)
        assertEquals(64, HexagramEngine.list.map { it.name }.toSet().size)

        for (up in 0 until 8) {
            for (down in 0 until 8) {
                val hex = HexagramEngine.fromBits(order[down] + order[up])
                assertEquals(matrix[up][down], hex?.id)
            }
        }
    }

    @Test
    fun `all 64 hexagrams support 384 flips and 64 related symmetries`() {
        val huMapping = intArrayOf(1, 2, 3, 2, 3, 4)

        for (h in HexagramEngine.list) {
            assertEquals(h, HexagramEngine.list[h.id - 1])
            assertEquals(h, HexagramEngine.get(h.id))
            assertEquals(h, HexagramEngine.get(h.id.toString()))
            assertEquals(h, HexagramEngine.fromBits(h.bits))
            assertTrue(HexagramSearch.search(h.name).contains(h))
            assertTrue(HexagramSearch.search(h.title).contains(h))

            val rel = requireNotNull(HexagramEngine.related(h.id))
            assertEquals(h, HexagramEngine.related(rel.zong.id)?.zong)
            assertEquals(h, HexagramEngine.related(rel.cuo.id)?.cuo)

            for (i in 0..5) {
                assertEquals(h.bits[5 - i], rel.zong.bits[i])
                assertNotEquals(h.bits[i], rel.cuo.bits[i])
                assertEquals(h.bits[huMapping[i]], rel.hu.bits[i])

                val changed = requireNotNull(HexagramEngine.flip(h.id, i))
                assertEquals(h, HexagramEngine.flip(changed.id, i))
                val deltas = (0..5).filter { j -> h.bits[j] != changed.bits[j] }
                assertEquals(listOf(i), deltas)
            }
        }
    }

    @Test
    fun `canonical related hexagrams and tongren single line flips match`() {
        fun relatedIds(id: Int): List<Int> {
            val rel = requireNotNull(HexagramEngine.related(id))
            return listOf(rel.hu.id, rel.zong.id, rel.cuo.id)
        }

        assertEquals(listOf(44, 14, 7), relatedIds(13))
        assertEquals(listOf(23, 4, 50), relatedIds(3))
        assertEquals(listOf(64, 64, 64), relatedIds(63))
        assertEquals(listOf(1, 1, 2), relatedIds(1))

        assertEquals(
            listOf(33, 1, 25, 37, 30, 49),
            (0..5).map { i -> HexagramEngine.flip(13, i)?.id },
        )
    }

    @Test
    fun `search supports all 17 canonical queries and edge cases`() {
        val singleMatchCases = listOf(
            "天火同人" to 13,
            "同人卦" to 13,
            "１３" to 13,
            "周易第十三卦" to 13,
            "第四十四卦" to 44,
            "六十四" to 64,
            "䷘" to 25,
            "天雷無妄" to 25,
            "兌為澤" to 58,
            "地山謙" to 15,
            "習坎" to 29,
            "天山遯" to 33,
            "乾上离下" to 13,
            "上乾下离" to 13,
            "坎" to 29,
            "谦" to 15,
            " 風 澤 中 孚 " to 61,
        )

        for ((query, expectedId) in singleMatchCases) {
            assertEquals(
                listOf(expectedId),
                HexagramSearch.search(query).map { it.id },
                "Query failed: $query",
            )
        }

        assertEquals(listOf(9, 62), HexagramSearch.search("小").map { it.id })
        assertEquals(15, HexagramSearch.search("水").size)
        assertEquals(64, HexagramSearch.search("").size)
        assertEquals(0, HexagramSearch.search("65").size)
        assertEquals(0, HexagramSearch.search("错误名字").size)

        assertNull(HexagramEngine.flip(13, 6))
        assertNull(HexagramEngine.flip(13, -1))
        assertNull(HexagramEngine.fromBits("101"))
        assertNull(HexagramEngine.related(0))
        assertNull(HexagramEngine.get(0))
        assertNull(HexagramEngine.get(65))
        assertNull(HexagramEngine.get("abc"))
    }

    @Test
    fun `line labels, position names, polarity, and prefix stripping match prototype`() {
        val tongrenBits = requireNotNull(HexagramEngine.get(13)).bits
        assertEquals(
            listOf("初九", "六二", "九三", "九四", "九五", "上九"),
            (0..5).map { HexagramEngine.lineLabel(tongrenBits, it) },
        )
        assertEquals(
            listOf("初六", "六二", "六三", "六四", "六五", "上六"),
            (0..5).map { HexagramEngine.lineLabel("000000", it) },
        )
        assertEquals("初爻", HexagramEngine.linePositionName(0))
        assertEquals("上爻", HexagramEngine.linePositionName(5))
        assertEquals("阳", HexagramEngine.polarityName('1'))
        assertEquals("阴", HexagramEngine.polarityName('0'))
        assertEquals("潜龙勿用。", HexagramEngine.stripLinePrefix("初九：潜龙勿用。", "初九"))
        assertEquals("潜龙勿用。", HexagramEngine.stripLinePrefix("潜龙勿用。", "初九"))
    }
}
