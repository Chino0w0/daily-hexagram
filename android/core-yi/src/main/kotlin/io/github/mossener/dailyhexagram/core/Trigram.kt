package io.github.mossener.dailyhexagram.core

enum class Trigram(
    val chineseName: String,
    val bits: String,
    val nature: String,
) {
    QIAN("乾", "111", "天"),
    DUI("兑", "110", "泽"),
    LI("离", "101", "火"),
    ZHEN("震", "100", "雷"),
    XUN("巽", "011", "风"),
    KAN("坎", "010", "水"),
    GEN("艮", "001", "山"),
    KUN("坤", "000", "地"),
    ;

    companion object {
        private val byName = entries.associateBy { it.chineseName }
        private val byBits = entries.associateBy { it.bits }

        fun fromChineseName(name: String): Trigram =
            requireNotNull(byName[name]) { "Unknown trigram: $name" }

        fun fromBits(bits: String): Trigram? = byBits[bits]
    }
}
