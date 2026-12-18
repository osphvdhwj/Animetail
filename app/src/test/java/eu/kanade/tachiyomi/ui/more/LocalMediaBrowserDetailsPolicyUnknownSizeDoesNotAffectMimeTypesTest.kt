package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserDetailsPolicyUnknownSizeDoesNotAffectMimeTypesTest {
    @Test fun verifiesSummary() {
        val item = LocalMediaBrowserDetailItem("unknown", "video/webm", false, 0L, 0L, "content://unknown", sizeAvailable = false)
        assertEquals(listOf("video/webm"), LocalMediaBrowserDetailsPolicy.summarize(listOf(item)).mimeTypes)
    }
}
