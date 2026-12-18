package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationLiveProgressUnknownSizeTest {
    @Test fun validatesAndFormatsProgress() {
        val p = LocalFileOperationLiveProgress.create(512_000, -1, "movie.mp4")!!
        assertEquals("movie.mp4 • 512.0 KB copied", p.summary)
        assertEquals(0f, p.fraction, 0.0001f)
    }
}
