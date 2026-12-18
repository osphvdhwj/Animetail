package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserDetailsPolicyMixedKnownAndUnknownSizesTest {
    @Test fun verifiesSummary() {
        val items = listOf(
            LocalMediaBrowserDetailItem("a", "video/mp4", false, 10L, true, 1L, "content://a"),
            LocalMediaBrowserDetailItem("b", "video/mp4", false, 0L, false, 2L, "content://b"),
            LocalMediaBrowserDetailItem("c", "video/mp4", false, 30L, true, 3L, "content://c"),
        )
        val summary = LocalMediaBrowserDetailsPolicy.summarize(items)
        assertEquals(40L, summary.knownSizeBytes)
        assertEquals(1, summary.unknownSizeCount)
    }
}
