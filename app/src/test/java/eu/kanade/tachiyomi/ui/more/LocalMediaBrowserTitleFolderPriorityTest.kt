package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserTitleFolderPriorityTest {
    @Test fun folderTitleOverridesPlaylistAndDestination() {
        assertEquals("Camera", LocalMediaBrowserUiPolicy.browserTitle(LocalVideoPage.RECENT, 0, "Camera", "Favorites", "Videos"))
    }
}
