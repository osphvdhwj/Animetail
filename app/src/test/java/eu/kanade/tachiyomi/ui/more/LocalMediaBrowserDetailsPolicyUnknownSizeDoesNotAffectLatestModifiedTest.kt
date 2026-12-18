package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserDetailsPolicyUnknownSizeDoesNotAffectLatestModifiedTest {
    @Test fun verifiesSummary() {
        val items = listOf(
            LocalMediaBrowserDetailItem("a", "video/mp4", false, 0L, false, 25L, "content://a"),
            LocalMediaBrowserDetailItem("b", "video/mp4", false, 5L, true, 10L, "content://b"),
        )
        assertEquals(25L, LocalMediaBrowserDetailsPolicy.summarize(items).latestModifiedSeconds)
    }
}
