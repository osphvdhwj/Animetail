package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertTrue
import org.junit.Test

class LocalMediaBrowserFilterVideoFallbackTest {
    @Test fun recognizesFilenameWhenProviderMimeIsGeneric() {
        assertTrue(LocalMediaBrowserFilter.matches("video", "application/octet-stream", false, "clip.MP4"))
    }
}
