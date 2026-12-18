package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserTitlePlaylistPriorityTest {
    @Test fun playlistTitleOverridesDestination() {
        assertEquals("Favorites", LocalMediaBrowserUiPolicy.browserTitle(LocalVideoPage.FOLDERS, 0, null, "Favorites", "Videos"))
    }
}
