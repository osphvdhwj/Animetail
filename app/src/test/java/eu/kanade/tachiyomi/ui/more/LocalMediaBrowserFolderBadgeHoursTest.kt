package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserFolderBadgeHoursTest {
    @Test fun formatsFolderDuration() {
        assertEquals("2h 5m", LocalMediaBrowserFolderBadgePolicy.durationLabel((2 * 3600L + 5 * 60L) * 1000L))
    }
}
