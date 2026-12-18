package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserTitleRecentTest {
    @Test fun recentDestinationUsesRecentsTitle() {
        assertEquals("Recents", LocalMediaBrowserUiPolicy.browserTitle(LocalVideoPage.RECENT, 0, null, null, "Videos"))
    }
}
