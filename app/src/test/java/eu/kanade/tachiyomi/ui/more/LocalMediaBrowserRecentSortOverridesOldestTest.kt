package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserRecentSortOverridesOldestTest {
    @Test fun recentIgnoresOldestFirstSort() {
        assertEquals("recent", LocalMediaBrowserSortPolicy.effectiveOrder("oldest", true))
    }
}