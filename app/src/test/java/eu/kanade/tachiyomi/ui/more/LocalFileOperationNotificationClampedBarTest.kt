package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationNotificationClampedBarTest {
    @Test fun formatsLiveCopyProgress() {
        assertEquals(1000, LocalFileOperationNotification.progressValue(0, 1, 2000L, 1000L))
    }
}
