package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserTitleSelectionPriorityTest {
    @Test fun selectionTitleOverridesFolderPlaylistAndPage() {
        assertEquals("3 selected", LocalMediaBrowserUiPolicy.browserTitle(LocalVideoPage.FILES, 3, "Camera", "Favorites", "Videos"))
    }
}
