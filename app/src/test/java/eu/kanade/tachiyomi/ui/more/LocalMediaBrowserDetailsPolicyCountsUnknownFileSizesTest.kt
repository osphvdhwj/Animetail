package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserDetailsPolicyCountsUnknownFileSizesTest {
    @Test fun verifiesSummary() {
        val summary = LocalMediaBrowserDetailsPolicy.summarize(listOf(item(-1L), item(50L)))
        assertEquals(1, summary.unknownSizeCount)
        assertEquals(50L, summary.knownSizeBytes)
    }
    private fun item(size: Long) = LocalMediaBrowserDetailItem("a", "video/mp4", false, size, 1L, "content://a")
}
