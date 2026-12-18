package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserLibraryKeepsOldestSortTest {
    @Test fun libraryKeepsRequestedOldestSort() {
        assertEquals("oldest", LocalMediaBrowserSortPolicy.effectiveOrder("oldest", false))
    }
}