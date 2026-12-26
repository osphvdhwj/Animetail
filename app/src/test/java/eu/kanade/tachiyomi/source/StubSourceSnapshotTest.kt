package eu.kanade.tachiyomi.source

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class StubSourceSnapshotTest {

    private data class StubSource(val id: Long, val name: String)

    @Test
    fun `replacement removes deleted rows and refreshes existing metadata`() {
        val snapshot = StubSourceSnapshot<StubSource> { it.id }
        snapshot.replace(listOf(StubSource(1L, "Old"), StubSource(2L, "Before")))

        snapshot.replace(listOf(StubSource(2L, "After"), StubSource(3L, "New")))

        assertNull(snapshot.get(1L))
        assertEquals("After", snapshot.get(2L)?.name)
        assertEquals(setOf(2L, 3L), snapshot.values().map { it.id }.toSet())
    }
}
