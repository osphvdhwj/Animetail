package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertTrue
import org.junit.Test

class LocalMediaBrowserFilterMimePriorityTest {
    @Test fun recognizesFilenameWhenProviderMimeIsGeneric() {
        assertTrue(LocalMediaBrowserFilter.matches("video", "video/mp4", false, "misleading.txt"))
    }
}
