package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Test

class LocalFileOperationReservationRejectsBlankTest {
    @Test fun blankSourceOrNameCannotBeReserved() {
        assertFalse(LocalFileOperationReservationPolicy.isAvailable("", "episode.mkv", emptyMap()))
        assertFalse(LocalFileOperationReservationPolicy.isAvailable("content://source/1", " ", emptyMap()))
    }
}
