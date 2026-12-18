package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserTitleFallbackTest {
    @Test fun libraryUsesProvidedLocalizedFallback() {
        assertEquals("Local videos", LocalMediaBrowserUiPolicy.browserTitle(LocalVideoPage.LIBRARY, 0, null, null, "Local videos"))
    }
}
