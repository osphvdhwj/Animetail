package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserDetailsPolicyFolderSizeDoesNotCountAsUnknownTest {
    @Test fun verifiesSummary() {
        val item = LocalMediaBrowserDetailItem("folder", "vnd.android.document/directory", true, 0L, 0L, "content://folder", sizeAvailable = false)
        assertEquals(0, LocalMediaBrowserDetailsPolicy.summarize(listOf(item)).unknownSizeCount)
    }
}
