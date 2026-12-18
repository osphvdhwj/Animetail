package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationNotificationZeroTotalTest {
    @Test fun formatsLiveCopyProgress() {
        assertEquals(0, LocalFileOperationNotification.progressValue(0, 1, 100L, 0L)); assertTrue(LocalFileOperationNotification.isIndeterminate(0L))
    }
}
