package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserSelectionAllDeduplicatesTest {
    @Test fun selectAllDeduplicatesRepeatedDocumentIds() {
        assertEquals(setOf("a", "b"), LocalMediaBrowserSelection.selectAll(listOf("a", "a", "b")))
    }
}