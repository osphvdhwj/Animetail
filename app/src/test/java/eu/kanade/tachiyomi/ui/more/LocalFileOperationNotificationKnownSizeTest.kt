package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationNotificationKnownSizeTest {
    @Test fun formatsLiveCopyProgress() {
        assertTrue(LocalFileOperationNotification.progress(2, 4, "movie.mp4", 1_000_000L, 4_000_000L).contains("1.0 MB / 4.0 MB"))
    }
}
