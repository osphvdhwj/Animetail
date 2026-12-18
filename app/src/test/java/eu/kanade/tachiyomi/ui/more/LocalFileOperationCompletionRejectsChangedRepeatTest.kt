package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Test

class LocalFileOperationCompletionRejectsChangedRepeatTest {
    @Test fun repeatedCompletionCannotChangeRecordedName() {
        assertFalse(LocalFileOperationCompletionPolicy.canMarkCompleted(true, "episode.mkv", "episode-final.mkv"))
    }
}
