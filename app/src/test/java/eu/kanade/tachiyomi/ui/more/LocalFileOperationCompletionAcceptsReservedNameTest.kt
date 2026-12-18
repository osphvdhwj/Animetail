package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationCompletionAcceptsReservedNameTest {
    @Test fun completionUsesItsReservedName() {
        assertTrue(LocalFileOperationCompletionPolicy.canMarkCompleted(false, "episode.mkv", "episode.mkv"))
    }
}
