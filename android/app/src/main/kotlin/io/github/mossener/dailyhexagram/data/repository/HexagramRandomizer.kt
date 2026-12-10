package io.github.mossener.dailyhexagram.data.repository

import java.security.SecureRandom

interface HexagramRandomizer {
    /** Returns a hexagram ID in 1..64. */
    fun nextHexagramId(): Int
}

class SecureHexagramRandomizer(
    private val random: SecureRandom = SecureRandom(),
) : HexagramRandomizer {
    override fun nextHexagramId(): Int = random.nextInt(64) + 1
}
