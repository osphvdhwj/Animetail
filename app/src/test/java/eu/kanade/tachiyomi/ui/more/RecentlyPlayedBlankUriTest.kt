package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Test

class RecentlyPlayedBlankUriTest {
    @Test fun blankUriIsNeverRecent() {
        assertFalse(LocalMediaBrowserRecentPlaybackPolicy.isRecentlyPlayed("", setOf("")))
    }
}
