package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserDetailsPolicySumsKnownFileSizesTest {
    @Test fun verifiesSummary() {
        val summary = LocalMediaBrowserDetailsPolicy.summarize(listOf(item(100L), item(250L)))
        assertEquals(350L, summary.knownSizeBytes)
    }
    private fun item(size: Long) = LocalMediaBrowserDetailItem("a", "video/mp4", false, size, 1L, "content://a")
}
