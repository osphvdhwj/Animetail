package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserDetailsPolicyMixedKnownAndUnknownSizesTest {
    @Test fun verifiesSummary() {
        val items = listOf(
            LocalMediaBrowserDetailItem("a", "video/mp4", false, 10L, 1L, "content://a", sizeAvailable = true),
            LocalMediaBrowserDetailItem("b", "video/mp4", false, 0L, 2L, "content://b", sizeAvailable = false),
            LocalMediaBrowserDetailItem("c", "video/mp4", false, 30L, 3L, "content://c", sizeAvailable = true),
        )
        val summary = LocalMediaBrowserDetailsPolicy.summarize(items)
        assertEquals(40L, summary.knownSizeBytes)
        assertEquals(1, summary.unknownSizeCount)
    }
}
