package eu.kanade.tachiyomi.ui.more

import android.content.ContentResolver
import android.net.Uri
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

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
    @Test
    fun providerMimeLookupExceptionUsesWildcard() {
        val resolver = mockk<ContentResolver>()
        val uri = mockk<Uri>()
        every { resolver.getType(uri) } throws IllegalStateException("provider unavailable")

        assertEquals("*/*", LocalMediaBrowserSharing.resolveMimeType(resolver, listOf(uri)))
    }

}
