package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserDetailsPolicyUsesLatestKnownModificationTimeTest {
    @Test fun verifiesSummary() {
        val items = listOf(item(10L), item(50L), item(0L))
        assertEquals(50L, LocalMediaBrowserDetailsPolicy.summarize(items).latestModifiedSeconds)
    }
    private fun item(time: Long) = LocalMediaBrowserDetailItem("a", "video/mp4", false, 1L, time, "content://a")
}
