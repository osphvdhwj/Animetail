package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertTrue
import org.junit.Test

class LocalMediaBrowserFilterDirectoryFallbackTest {
    @Test fun recognizesFilenameWhenProviderMimeIsGeneric() {
        assertTrue(LocalMediaBrowserFilter.matches("video", "vnd.android.document/directory", true, "Movies"))
    }
}
