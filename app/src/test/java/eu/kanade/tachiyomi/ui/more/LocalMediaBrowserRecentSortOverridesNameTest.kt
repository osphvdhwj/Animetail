package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserRecentSortOverridesNameTest {
    @Test fun recentIgnoresNameSort() {
        assertEquals("recent", LocalMediaBrowserSortPolicy.effectiveOrder("name", true))
    }
}