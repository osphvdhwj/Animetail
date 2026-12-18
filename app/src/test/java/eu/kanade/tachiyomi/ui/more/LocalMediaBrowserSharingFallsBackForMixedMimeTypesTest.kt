package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserSharingFallsBackForMixedMimeTypesTest {
    @Test fun verifiesPolicy() {
        assertEquals("*/*", LocalMediaBrowserSharing.resolveMimeType(listOf("video/mp4", "image/jpeg")))
        assertEquals("*/*", LocalMediaBrowserSharing.resolveMimeType(listOf(null, "")))
    }
}
