package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserLibraryKeepsNameSortTest {
    @Test fun libraryKeepsRequestedNameSort() {
        assertEquals("name", LocalMediaBrowserSortPolicy.effectiveOrder("name", false))
    }
}