package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserFolderBadgeMinutesTest {
    @Test fun formatsFolderDuration() {
        assertEquals("12m", LocalMediaBrowserFolderBadgePolicy.durationLabel(12 * 60_000L))
    }
}
