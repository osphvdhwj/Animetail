package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Test

class LocalFileOperationCompletionRejectsMissingReservationTest {
    @Test fun missingReservationCannotBeCompleted() {
        assertFalse(LocalFileOperationCompletionPolicy.canMarkCompleted(false, null, "episode.mkv"))
    }
}
