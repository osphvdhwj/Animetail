package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserDetailsPolicyDeduplicatesAndSortsMimeTypesTest {
    @Test fun verifiesSummary() {
        val summary = LocalMediaBrowserDetailsPolicy.summarize(listOf(item("video/mp4"), item("image/jpeg"), item("video/mp4")))
        assertEquals(listOf("image/jpeg", "video/mp4"), summary.mimeTypes)
    }
    private fun item(type: String) = LocalMediaBrowserDetailItem("a", type, false, 1L, 1L, "content://a")
}
