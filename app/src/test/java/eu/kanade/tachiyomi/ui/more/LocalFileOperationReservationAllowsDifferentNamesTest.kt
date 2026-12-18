package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationReservationAllowsDifferentNamesTest {
    @Test fun differentSourcesMayReserveDifferentNames() {
        assertTrue(LocalFileOperationReservationPolicy.isAvailable(
            "content://source/2", "episode-2.mkv",
            mapOf("content://source/1" to "episode-1.mkv"),
        ))
    }
}
