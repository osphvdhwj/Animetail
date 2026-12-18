package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertTrue
import org.junit.Test

class LocalMediaBrowserFilterImageFallbackTest {
    @Test fun recognizesFilenameWhenProviderMimeIsGeneric() {
        assertTrue(LocalMediaBrowserFilter.matches("image", "application/octet-stream", false, "cover.webp"))
    }
}
