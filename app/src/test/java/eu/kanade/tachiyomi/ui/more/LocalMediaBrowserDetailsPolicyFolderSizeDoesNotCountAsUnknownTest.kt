package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserDetailsPolicyFolderSizeDoesNotCountAsUnknownTest {
    @Test fun verifiesSummary() {
        val item = LocalMediaBrowserDetailItem("folder", "vnd.android.document/directory", true, 0L, false, 0L, "content://folder")
        assertEquals(0, LocalMediaBrowserDetailsPolicy.summarize(listOf(item)).unknownSizeCount)
    }
}
