package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Test

class RecentlyPlayedMissingTest {
    @Test fun doesNotMatchUriOutsideHistory() {
        assertFalse(LocalMediaBrowserRecentPlaybackPolicy.isRecentlyPlayed("content://media/2", setOf("content://media/1")))
    }
}
