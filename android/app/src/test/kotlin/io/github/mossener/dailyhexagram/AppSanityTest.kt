package io.github.mossener.dailyhexagram

import io.github.mossener.dailyhexagram.core.YiCorePlaceholder
import org.junit.Assert.assertEquals
import org.junit.Test

class AppSanityTest {
    @Test
    fun coreEngineVersionIsAvailable() {
        assertEquals("v1-2026-12-10", YiCorePlaceholder.ENGINE_VERSION)
    }
}
