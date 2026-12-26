package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserSharingResolveMimeTypeTest {
    @Test
    fun identicalConcreteTypesKeepSpecificMimeType() {
        assertEquals("video/mp4", LocalMediaBrowserSharing.resolveMimeType(listOf("video/mp4", "video/mp4")))
    }

    @Test
    fun heterogeneousTypesUseWildcard() {
        assertEquals("*/*", LocalMediaBrowserSharing.resolveMimeType(listOf("video/mp4", "image/jpeg")))
    }

    @Test
    fun unknownProviderTypeUsesWildcard() {
        assertEquals("*/*", LocalMediaBrowserSharing.resolveMimeType(listOf("video/mp4", null)))
    }

    @Test
    fun blankProviderTypeUsesWildcard() {
        assertEquals("*/*", LocalMediaBrowserSharing.resolveMimeType(listOf("video/mp4", "  ")))
    }

    @Test
    fun emptySelectionUsesWildcard() {
        assertEquals("*/*", LocalMediaBrowserSharing.resolveMimeType(emptyList()))
    }
}
