package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationNotificationUnknownSizeTest {
    @Test fun formatsLiveCopyProgress() {
        assertEquals("1 of 2 • movie.mp4", LocalFileOperationNotification.progress(1, 2, "movie.mp4", null, null))
    }
}
