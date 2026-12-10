package io.github.mossener.dailyhexagram.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class YiCorePlaceholderTest {
    @Test
    fun `placeholder exposes expected engine version`() {
        assertEquals("v1-2026-12-10", YiCorePlaceholder.ENGINE_VERSION)
    }
}
