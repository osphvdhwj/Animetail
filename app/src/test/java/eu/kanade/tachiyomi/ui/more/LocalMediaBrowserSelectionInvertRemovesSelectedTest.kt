package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserSelectionInvertRemovesSelectedTest {
    @Test fun removesSelectedVisibleItems() {
        assertEquals(emptySet<String>(), LocalMediaBrowserSelection.invertSelection(setOf("a", "b"), listOf("a", "b")))
    }
}