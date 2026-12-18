package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserSelectionInvertAddsUnselectedTest {
    @Test fun addsVisibleItemsThatWereNotSelected() {
        assertEquals(setOf("a", "b"), LocalMediaBrowserSelection.invertSelection(setOf("a"), listOf("a", "b")))
    }
}