package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationNotificationUnknownTotalTest {
    @Test fun formatsLiveCopyProgress() {
        assertTrue(LocalFileOperationNotification.progress(0, 1, "movie.mp4", 1024L, -1L).contains("copied"))
    }
}
