package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test

class LocalFileOperationReservationKeepsExistingTest {
    @Test fun existingReservationIsOnlyIdempotentForSameName() {
        assertTrue(LocalFileOperationReservationPolicy.canKeepReservation("episode.mkv", "episode.mkv"))
        assertFalse(LocalFileOperationReservationPolicy.canKeepReservation("episode.mkv", "episode (1).mkv"))
    }
}
