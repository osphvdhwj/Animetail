package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationReservationAllowsOwnerTest {
    @Test fun aSourceDoesNotConflictWithItsOwnReservation() {
        assertTrue(LocalFileOperationReservationPolicy.isAvailable(
            "content://source/1", "episode.mkv",
            mapOf("content://source/1" to "episode.mkv"),
        ))
    }
}
