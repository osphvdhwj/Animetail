package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalFileOperationNotificationTest {
    @Test fun copyAndMoveHaveAccurateNotificationTitles() {
        assertEquals("Copying files", LocalFileOperationNotification.title("copy"))
        assertEquals("Moving files", LocalFileOperationNotification.title("move"))
        assertEquals("Preparing move", LocalFileOperationNotification.preparing("move"))
    }

    @Test fun progressTextUsesNonNegativeCounts() {
        assertEquals("0 of 4 • video.mp4", LocalFileOperationNotification.progress(-2, 4, "video.mp4"))
        assertEquals("4 of 4 • video.mp4", LocalFileOperationNotification.progress(9, 4, "video.mp4"))
    }
}
