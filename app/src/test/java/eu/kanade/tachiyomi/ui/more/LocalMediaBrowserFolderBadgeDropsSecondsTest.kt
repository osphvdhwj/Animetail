package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserFolderBadgeDropsSecondsTest {
    @Test fun formatsFolderDuration() {
        assertEquals("1h 0m", LocalMediaBrowserFolderBadgePolicy.durationLabel(3_600_999L))
    }
}
