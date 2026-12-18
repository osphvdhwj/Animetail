package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertTrue
import org.junit.Test

class RecentlyPlayedMatchTest {
    @Test fun matchesUriInPlaybackHistory() {
        assertTrue(LocalMediaBrowserRecentPlaybackPolicy.isRecentlyPlayed("content://media/1", setOf("content://media/1")))
    }
}
