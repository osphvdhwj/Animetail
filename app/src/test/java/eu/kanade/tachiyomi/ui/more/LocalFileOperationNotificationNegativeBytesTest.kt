package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationNotificationNegativeBytesTest {
    @Test fun formatsLiveCopyProgress() {
        assertEquals("0 of 1 • movie.mp4", LocalFileOperationNotification.progress(0, 1, "movie.mp4", -1L, 100L))
    }
}
