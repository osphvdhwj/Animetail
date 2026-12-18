package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationLiveProgressKnownSizeTest {
    @Test fun validatesAndFormatsProgress() {
        val p = LocalFileOperationLiveProgress.create(1_000_000, 4_000_000, "movie.mp4")!!
        assertEquals("movie.mp4 • 1.0 MB / 4.0 MB", p.summary)
        assertEquals(0.25f, p.fraction, 0.0001f)
    }
}
