package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Test

class LocalFileOperationReservationRejectsCaseCollisionTest {
    @Test fun namesAreComparedWithoutCaseSensitivity() {
        assertFalse(LocalFileOperationReservationPolicy.isAvailable(
            "content://source/2", "EPISODE.MKV",
            mapOf("content://source/1" to "episode.mkv"),
        ))
    }
}
