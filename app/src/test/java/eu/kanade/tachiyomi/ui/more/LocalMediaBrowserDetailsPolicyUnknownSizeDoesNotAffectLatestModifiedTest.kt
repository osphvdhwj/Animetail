package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserDetailsPolicyUnknownSizeDoesNotAffectLatestModifiedTest {
    @Test fun verifiesSummary() {
        val items = listOf(
            LocalMediaBrowserDetailItem("a", "video/mp4", false, 0L, 25L, "content://a", sizeAvailable = false),
            LocalMediaBrowserDetailItem("b", "video/mp4", false, 5L, 10L, "content://b", sizeAvailable = true),
        )
        assertEquals(25L, LocalMediaBrowserDetailsPolicy.summarize(items).latestModifiedSeconds)
    }
}
