package io.github.mossener.dailyhexagram

import io.github.mossener.dailyhexagram.core.HexagramEngine
import org.junit.Assert.assertEquals
import org.junit.Test

class AppSanityTest {
    @Test
    fun coreEngineProvidesSixtyFourHexagrams() {
        assertEquals(64, HexagramEngine.list.size)
        assertEquals("天火同人", HexagramEngine.get(13)?.title)
    }
}
