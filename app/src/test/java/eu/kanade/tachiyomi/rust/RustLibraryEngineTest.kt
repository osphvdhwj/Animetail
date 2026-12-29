package eu.kanade.tachiyomi.rust

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class RustLibraryEngineTest {
    @Test
    fun `findNextUnseenIndex returns first unseen when descending is false`() {
        val flags = intArrayOf(1, 0, 1)
        assertEquals(1, RustLibraryEngine.findNextUnseenIndexKotlin(flags, descending = false))
    }

    @Test
    fun `findNextUnseenIndex returns last unseen when descending is true`() {
        val flags = intArrayOf(0, 1, 0)
        assertEquals(2, RustLibraryEngine.findNextUnseenIndexKotlin(flags, descending = true))
    }

    @Test
    fun `findNextUnseenIndex returns -1 for empty input via public entry point`() {
        assertEquals(-1, RustLibraryEngine.findNextUnseenIndex(intArrayOf(), descending = false))
    }
}
EOF