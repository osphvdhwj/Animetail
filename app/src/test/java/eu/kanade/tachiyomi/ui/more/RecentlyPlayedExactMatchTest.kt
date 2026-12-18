package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Test

class RecentlyPlayedExactMatchTest {
    @Test fun partialUriMatchIsNotAccepted() {
        assertFalse(LocalMediaBrowserRecentPlaybackPolicy.isRecentlyPlayed("content://media/10", setOf("content://media/1")))
    }
}
