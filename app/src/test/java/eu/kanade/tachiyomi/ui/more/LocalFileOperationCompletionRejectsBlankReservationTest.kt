package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Test

class LocalFileOperationCompletionRejectsBlankReservationTest {
    @Test fun blankReservationCannotBeCompleted() {
        assertFalse(LocalFileOperationCompletionPolicy.canMarkCompleted(false, " ", "episode.mkv"))
    }
}
