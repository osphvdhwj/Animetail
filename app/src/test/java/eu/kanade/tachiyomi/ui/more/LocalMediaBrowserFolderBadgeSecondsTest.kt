package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserFolderBadgeSecondsTest {
    @Test fun formatsFolderDuration() {
        assertEquals("45s", LocalMediaBrowserFolderBadgePolicy.durationLabel(45_000L))
    }
}
