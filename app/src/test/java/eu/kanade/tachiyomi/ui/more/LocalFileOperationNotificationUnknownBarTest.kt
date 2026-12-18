package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationNotificationUnknownBarTest {
    @Test fun formatsLiveCopyProgress() {
        assertEquals(1, LocalFileOperationNotification.progressMaximum(0, 1, null)); assertEquals(0, LocalFileOperationNotification.progressValue(0, 1, null, null)); assertTrue(LocalFileOperationNotification.isIndeterminate(null))
    }
}
