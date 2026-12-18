package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserTitleFilesTest {
    @Test fun filesDestinationUsesFilesTitle() {
        assertEquals("Files", LocalMediaBrowserUiPolicy.browserTitle(LocalVideoPage.FILES, 0, null, null, "Videos"))
    }
}
