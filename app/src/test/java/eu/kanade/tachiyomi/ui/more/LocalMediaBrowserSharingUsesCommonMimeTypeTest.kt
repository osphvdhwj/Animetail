package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserSharingUsesCommonMimeTypeTest {
    @Test fun verifiesPolicy() {
        assertEquals("video/mp4", LocalMediaBrowserSharing.resolveMimeType(listOf("video/mp4", "video/mp4")))
    }
}
