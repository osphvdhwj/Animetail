package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Test

class RecentlyPlayedCaseSensitiveTest {
    @Test fun uriComparisonRemainsExact() {
        assertFalse(LocalMediaBrowserRecentPlaybackPolicy.isRecentlyPlayed("CONTENT://MEDIA/1", setOf("content://media/1")))
    }
}
