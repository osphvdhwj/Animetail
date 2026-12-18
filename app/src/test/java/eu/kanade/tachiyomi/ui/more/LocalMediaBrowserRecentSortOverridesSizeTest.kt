package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserRecentSortOverridesSizeTest {
    @Test fun recentIgnoresSizeSort() {
        assertEquals("recent", LocalMediaBrowserSortPolicy.effectiveOrder("size", true))
    }
}