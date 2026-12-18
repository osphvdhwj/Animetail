package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Test

class LocalFileOperationCompletionRejectsDifferentNameTest {
    @Test fun completionCannotReplaceReservation() {
        assertFalse(LocalFileOperationCompletionPolicy.canMarkCompleted(false, "episode.mkv", "episode (1).mkv"))
    }
}
