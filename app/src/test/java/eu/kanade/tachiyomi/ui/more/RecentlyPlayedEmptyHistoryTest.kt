package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Test

class RecentlyPlayedEmptyHistoryTest {
    @Test fun emptyHistoryNeverMarksVideoRecent() {
        assertFalse(LocalMediaBrowserRecentPlaybackPolicy.isRecentlyPlayed("content://media/1", emptySet()))
    }
}
