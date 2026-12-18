package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Test

class LocalFileOperationCompletionRejectsBlankNameTest {
    @Test fun blankCompletedNameIsRejected() {
        assertFalse(LocalFileOperationCompletionPolicy.canMarkCompleted(false, "episode.mkv", " "))
    }
}
