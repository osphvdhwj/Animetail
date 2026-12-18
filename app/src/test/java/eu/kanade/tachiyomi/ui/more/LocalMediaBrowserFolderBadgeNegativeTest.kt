package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserFolderBadgeNegativeTest {
    @Test fun formatsFolderDuration() {
        assertEquals(null, LocalMediaBrowserFolderBadgePolicy.durationLabel(-1L))
    }
}
