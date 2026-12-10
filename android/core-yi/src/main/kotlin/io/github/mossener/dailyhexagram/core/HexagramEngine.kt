package io.github.mossener.dailyhexagram.core

object HexagramEngine {
    private data class Seed(val name: String, val upper: Trigram, val lower: Trigram)

    private val cnDigits = charArrayOf('零', '一', '二', '三', '四', '五', '六', '七', '八', '九')
    private val positionNames = arrayOf("初爻", "二爻", "三爻", "四爻", "五爻", "上爻")

    private val seeds = listOf(
        Seed("乾", Trigram.QIAN, Trigram.QIAN),
        Seed("坤", Trigram.KUN, Trigram.KUN),
        Seed("屯", Trigram.KAN, Trigram.ZHEN),
        Seed("蒙", Trigram.GEN, Trigram.KAN),
        Seed("需", Trigram.KAN, Trigram.QIAN),
        Seed("讼", Trigram.QIAN, Trigram.KAN),
        Seed("师", Trigram.KUN, Trigram.KAN),
        Seed("比", Trigram.KAN, Trigram.KUN),
        Seed("小畜", Trigram.XUN, Trigram.QIAN),
        Seed("履", Trigram.QIAN, Trigram.DUI),
        Seed("泰", Trigram.KUN, Trigram.QIAN),
        Seed("否", Trigram.QIAN, Trigram.KUN),
        Seed("同人", Trigram.QIAN, Trigram.LI),
        Seed("大有", Trigram.LI, Trigram.QIAN),
        Seed("谦", Trigram.KUN, Trigram.GEN),
        Seed("豫", Trigram.ZHEN, Trigram.KUN),
        Seed("随", Trigram.DUI, Trigram.ZHEN),
        Seed("蛊", Trigram.GEN, Trigram.XUN),
        Seed("临", Trigram.KUN, Trigram.DUI),
        Seed("观", Trigram.XUN, Trigram.KUN),
        Seed("噬嗑", Trigram.LI, Trigram.ZHEN),
        Seed("贲", Trigram.GEN, Trigram.LI),
        Seed("剥", Trigram.GEN, Trigram.KUN),
        Seed("复", Trigram.KUN, Trigram.ZHEN),
        Seed("无妄", Trigram.QIAN, Trigram.ZHEN),
        Seed("大畜", Trigram.GEN, Trigram.QIAN),
        Seed("颐", Trigram.GEN, Trigram.ZHEN),
        Seed("大过", Trigram.DUI, Trigram.XUN),
        Seed("坎", Trigram.KAN, Trigram.KAN),
        Seed("离", Trigram.LI, Trigram.LI),
        Seed("咸", Trigram.DUI, Trigram.GEN),
        Seed("恒", Trigram.ZHEN, Trigram.XUN),
        Seed("遁", Trigram.QIAN, Trigram.GEN),
        Seed("大壮", Trigram.ZHEN, Trigram.QIAN),
        Seed("晋", Trigram.LI, Trigram.KUN),
        Seed("明夷", Trigram.KUN, Trigram.LI),
        Seed("家人", Trigram.XUN, Trigram.LI),
        Seed("睽", Trigram.LI, Trigram.DUI),
        Seed("蹇", Trigram.KAN, Trigram.GEN),
        Seed("解", Trigram.ZHEN, Trigram.KAN),
        Seed("损", Trigram.GEN, Trigram.DUI),
        Seed("益", Trigram.XUN, Trigram.ZHEN),
        Seed("夬", Trigram.DUI, Trigram.QIAN),
        Seed("姤", Trigram.QIAN, Trigram.XUN),
        Seed("萃", Trigram.DUI, Trigram.KUN),
        Seed("升", Trigram.KUN, Trigram.XUN),
        Seed("困", Trigram.DUI, Trigram.KAN),
        Seed("井", Trigram.KAN, Trigram.XUN),
        Seed("革", Trigram.DUI, Trigram.LI),
        Seed("鼎", Trigram.LI, Trigram.XUN),
        Seed("震", Trigram.ZHEN, Trigram.ZHEN),
        Seed("艮", Trigram.GEN, Trigram.GEN),
        Seed("渐", Trigram.XUN, Trigram.GEN),
        Seed("归妹", Trigram.ZHEN, Trigram.DUI),
        Seed("丰", Trigram.ZHEN, Trigram.LI),
        Seed("旅", Trigram.LI, Trigram.GEN),
        Seed("巽", Trigram.XUN, Trigram.XUN),
        Seed("兑", Trigram.DUI, Trigram.DUI),
        Seed("涣", Trigram.XUN, Trigram.KAN),
        Seed("节", Trigram.KAN, Trigram.DUI),
        Seed("中孚", Trigram.XUN, Trigram.DUI),
        Seed("小过", Trigram.ZHEN, Trigram.GEN),
        Seed("既济", Trigram.KAN, Trigram.LI),
        Seed("未济", Trigram.LI, Trigram.KAN),
    )

    val list: List<Hexagram> = seeds.mapIndexed { index, seed ->
        val title = if (seed.upper == seed.lower) {
            "${seed.upper.chineseName}为${seed.upper.nature}"
        } else {
            "${seed.upper.nature}${seed.lower.nature}${seed.name}"
        }
        Hexagram(
            id = index + 1,
            name = seed.name,
            title = title,
            upper = seed.upper,
            lower = seed.lower,
            bits = seed.lower.bits + seed.upper.bits,
        )
    }

    private val byBits: Map<String, Hexagram> = list.associateBy { it.bits }
    private val digitsRegex = Regex("^\\d+$")
    private val linePrefixSeparatorRegex = Regex("^[：:、，,。\\s]")
    private val leadingSeparatorsRegex = Regex("^[：:、，,。\\s]+")

    fun get(id: Int): Hexagram? = if (id in 1..64) list[id - 1] else null

    fun get(idStr: String?): Hexagram? {
        if (idStr == null || !digitsRegex.matches(idStr)) return null
        val parsed = idStr.toIntOrNull() ?: return null
        return get(parsed)
    }

    fun fromBits(bits: String?): Hexagram? = if (bits == null) null else byBits[bits]

    fun flip(id: Int, index: Int): Hexagram? {
        val h = get(id) ?: return null
        if (index !in 0..5) return null
        val flippedBit = if (h.bits[index] == '1') '0' else '1'
        val nextBits = h.bits.substring(0, index) + flippedBit + h.bits.substring(index + 1)
        return fromBits(nextBits)
    }

    fun related(id: Int): RelatedHexagrams? {
        val h = get(id) ?: return null
        val s = h.bits
        val hu = fromBits(s.substring(1, 4) + s.substring(2, 5)) ?: return null
        val zong = fromBits(s.reversed()) ?: return null
        val cuo = fromBits(s.map { if (it == '1') '0' else '1' }.joinToString("")) ?: return null
        return RelatedHexagrams(hu = hu, zong = zong, cuo = cuo)
    }

    fun lineLabel(bits: String, index: Int): String {
        require(bits.length == 6 && bits.all { it == '0' || it == '1' }) {
            "Expected 6-bit binary string, got: $bits"
        }
        require(index in 0..5) { "Line index out of bounds: $index" }
        val num = if (bits[index] == '1') '九' else '六'
        return when (index) {
            0 -> "初$num"
            5 -> "上$num"
            else -> "$num${cnDigits[index + 1]}"
        }
    }

    fun linePositionName(index: Int): String {
        require(index in 0..5) { "Line index out of bounds: $index" }
        return positionNames[index]
    }

    fun polarityName(bit: Char): String = when (bit) {
        '1' -> "阳"
        '0' -> "阴"
        else -> throw IllegalArgumentException("Expected bit '0' or '1', got: $bit")
    }

    fun stripLinePrefix(text: String, label: String): String {
        val raw = text.trim()
        if (!raw.startsWith(label)) return raw
        val rest = raw.substring(label.length)
        return if (linePrefixSeparatorRegex.containsMatchIn(rest)) {
            rest.replace(leadingSeparatorsRegex, "")
        } else {
            raw
        }
    }
}
