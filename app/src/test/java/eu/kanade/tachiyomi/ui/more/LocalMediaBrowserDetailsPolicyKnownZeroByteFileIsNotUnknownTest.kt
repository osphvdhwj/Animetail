package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserDetailsPolicyKnownZeroByteFileIsNotUnknownTest {
    @Test fun verifiesSummary() {
        val summary = LocalMediaBrowserDetailsPolicy.summarize(listOf(
            LocalMediaBrowserDetailItem("empty", "text/plain", false, 0L, 10L, "content://empty", sizeAvailable = true),
        ))
        assertEquals(0L, summary.knownSizeBytes)
        assertEquals(0, summary.unknownSizeCount)
    }
}
