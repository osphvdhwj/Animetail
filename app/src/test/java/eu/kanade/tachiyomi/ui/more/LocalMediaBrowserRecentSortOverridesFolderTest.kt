package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserRecentSortOverridesFolderTest {
    @Test fun recentIgnoresFolderSort() {
        assertEquals("recent", LocalMediaBrowserSortPolicy.effectiveOrder("folder", true))
    }
}