package eu.kanade.tachiyomi.ui.more

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LocalMediaBrowserSharingFallsBackForMixedMimeTypesTest {
    @Test fun verifiesPolicy() {
        assertEquals("*/*", LocalMediaBrowserSharing.resolveMimeType(listOf("video/mp4", "image/jpeg")))
        assertEquals("*/*", LocalMediaBrowserSharing.resolveMimeType(listOf(null, "")))
    }
}
