package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationCompletionIsIdempotentTest {
    @Test fun repeatedCompletionWithSameNameIsSafe() {
        assertTrue(LocalFileOperationCompletionPolicy.canMarkCompleted(true, "episode.mkv", "episode.mkv"))
    }
}
