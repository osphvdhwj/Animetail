package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationReservationAllowsUnreservedTest {
    @Test fun unreservedNameIsAvailable() {
        assertTrue(LocalFileOperationReservationPolicy.isAvailable(
            "content://source/1", "episode.mkv", emptyMap(),
        ))
    }
}
