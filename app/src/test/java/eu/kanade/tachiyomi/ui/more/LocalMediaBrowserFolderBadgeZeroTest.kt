package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserFolderBadgeZeroTest {
    @Test fun formatsFolderDuration() {
        assertEquals(null, LocalMediaBrowserFolderBadgePolicy.durationLabel(0L))
    }
}
