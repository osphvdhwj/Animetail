package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserTitleHomeTest {
    @Test fun foldersDestinationUsesHomeTitle() {
        assertEquals("Home", LocalMediaBrowserUiPolicy.browserTitle(LocalVideoPage.FOLDERS, 0, null, null, "Videos"))
    }
}
