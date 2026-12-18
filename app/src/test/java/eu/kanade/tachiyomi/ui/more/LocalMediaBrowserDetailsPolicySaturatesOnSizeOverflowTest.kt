package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserDetailsPolicySaturatesOnSizeOverflowTest {
    @Test fun verifiesSummary() {
        val items = listOf(item(Long.MAX_VALUE), item(1L))
        assertEquals(Long.MAX_VALUE, LocalMediaBrowserDetailsPolicy.summarize(items).knownSizeBytes)
    }
    private fun item(size: Long) = LocalMediaBrowserDetailItem("a", "video/mp4", false, size, 1L, "content://a")
}
