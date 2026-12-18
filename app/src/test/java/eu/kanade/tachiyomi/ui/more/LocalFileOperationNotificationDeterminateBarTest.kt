package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationNotificationDeterminateBarTest {
    @Test fun formatsLiveCopyProgress() {
        assertEquals(1000, LocalFileOperationNotification.progressMaximum(0, 1, 1000L)); assertEquals(500, LocalFileOperationNotification.progressValue(0, 1, 500L, 1000L))
    }
}
