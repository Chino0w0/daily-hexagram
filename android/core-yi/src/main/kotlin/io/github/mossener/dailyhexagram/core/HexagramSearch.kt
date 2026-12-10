package io.github.mossener.dailyhexagram.core

import java.text.Normalizer

object HexagramSearch {
    private val variants: Map<Char, Char> = mapOf(
        '幹' to '乾',
        '干' to '乾',
        '訟' to '讼',
        '師' to '师',
        '風' to '风',
        '澤' to '泽',
        '謙' to '谦',
        '隨' to '随',
        '蠱' to '蛊',
        '臨' to '临',
        '觀' to '观',
        '賁' to '贲',
        '剝' to '剥',
        '復' to '复',
        '無' to '无',
        '頤' to '颐',
        '過' to '过',
        '離' to '离',
        '恆' to '恒',
        '遯' to '遁',
        '壯' to '壮',
        '晉' to '晋',
        '損' to '损',
        '昇' to '升',
        '漸' to '渐',
        '歸' to '归',
        '豐' to '丰',
        '兌' to '兑',
        '渙' to '涣',
        '節' to '节',
        '濟' to '济',
        '為' to '为',
        '爲' to '为',
        '純' to '纯',
        '習' to '习',
        '經' to '经',
        '兩' to '两',
        '〇' to '零',
    )

    private const val DIGITS = "零一二三四五六七八九"
    private val stripPunctuationRegex = Regex("[\\s·.。_：:、\\-《》〈〉（）()]")
    private val leadingPrefixRegex = Regex("^(?:周易|易经)")
    private val leadingDiRegex = Regex("^第")
    private val trailingGuaRegex = Regex("卦$")
    private val asciiDigitsRegex = Regex("^\\d+$")
    private val upperOrLowerRegex = Regex("[上下]")

    private fun ordinal(n: Int): String = if (n < 10) {
        DIGITS[n].toString()
    } else {
        val tens = if (n < 20) "" else DIGITS[n / 10].toString()
        val ones = if (n % 10 != 0) DIGITS[n % 10].toString() else ""
        "${tens}十$ones"
    }

    private val ordinals: Map<String, Int> = HexagramEngine.list.associate { ordinal(it.id) to it.id }

    fun normalize(input: String?): String {
        val nfkc = Normalizer.normalize(input ?: "", Normalizer.Form.NFKC)
        val mapped = buildString(nfkc.length) {
            for (ch in nfkc) {
                append(variants[ch] ?: ch)
            }
        }
        return mapped.replace(stripPunctuationRegex, "")
    }

    fun search(query: String?): List<Hexagram> {
        val q = normalize(query)
            .replace(leadingPrefixRegex, "")
            .replace(leadingDiRegex, "")
            .replace(trailingGuaRegex, "")
        if (q.isEmpty()) return HexagramEngine.list

        if (asciiDigitsRegex.matches(q) || ordinals.containsKey(q)) {
            val h = if (ordinals.containsKey(q)) {
                HexagramEngine.get(ordinals.getValue(q))
            } else {
                HexagramEngine.get(q)
            }
            return if (h != null) listOf(h) else emptyList()
        }

        val hasPositionWords = upperOrLowerRegex.containsMatchIn(q)
        return HexagramEngine.list.filter { h ->
            val aliases = mutableListOf<String>()
            if (h.upper == h.lower) {
                aliases += "纯${h.name}"
                aliases += "重${h.name}"
                aliases += "上下${h.name}"
            }
            if (h.id == 29) {
                aliases += "习坎"
            }
            if (hasPositionWords) {
                aliases += "${h.upper.chineseName}上${h.lower.chineseName}下"
                aliases += "上${h.upper.chineseName}下${h.lower.chineseName}"
            }
            val unicodeSymbol = String(Character.toChars(0x4DBF + h.id))
            val targets = listOf(h.title, h.name, "${h.id}${h.title}", unicodeSymbol) + aliases
            targets.any { word -> word.contains(q) }
        }
    }
}
