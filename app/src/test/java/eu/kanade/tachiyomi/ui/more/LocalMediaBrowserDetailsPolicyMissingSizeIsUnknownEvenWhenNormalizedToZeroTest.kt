package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserDetailsPolicyMissingSizeIsUnknownEvenWhenNormalizedToZeroTest {
    @Test fun verifiesSummary() {
        val item = LocalMediaBrowserDetailItem("unknown", "video/mp4", false, 0L, 0L, "content://unknown", sizeAvailable = false)
        assertEquals(1, LocalMediaBrowserDetailsPolicy.summarize(listOf(item)).unknownSizeCount)
    }
}
