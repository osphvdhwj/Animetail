package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserRecentFolderSortTest {
    @Test fun recentFolderUsesPlaybackChronology() {
        assertEquals("recent", LocalMediaBrowserSortPolicy.effectiveOrder("duration", true))
    }
}