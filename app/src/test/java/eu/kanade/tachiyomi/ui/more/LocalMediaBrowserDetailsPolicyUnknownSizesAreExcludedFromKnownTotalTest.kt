package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserDetailsPolicyUnknownSizesAreExcludedFromKnownTotalTest {
    @Test fun verifiesSummary() {
        val summary = LocalMediaBrowserDetailsPolicy.summarize(listOf(item(90L, true), item(0L, false)))
        assertEquals(90L, summary.knownSizeBytes)
        assertEquals(1, summary.unknownSizeCount)
    }
    private fun item(size: Long, known: Boolean) =
        LocalMediaBrowserDetailItem("video", "video/mp4", false, size, 10L, "content://video", sizeAvailable = known)
}
