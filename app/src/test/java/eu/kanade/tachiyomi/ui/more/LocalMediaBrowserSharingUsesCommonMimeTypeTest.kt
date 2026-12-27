package eu.kanade.tachiyomi.ui.more

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LocalMediaBrowserSharingUsesCommonMimeTypeTest {
    @Test fun verifiesPolicy() {
        assertEquals("video/mp4", LocalMediaBrowserSharing.resolveMimeType(listOf("video/mp4", "video/mp4")))
    }
}
