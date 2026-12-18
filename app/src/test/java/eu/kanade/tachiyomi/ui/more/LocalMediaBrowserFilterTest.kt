package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalMediaBrowserFilterTest {
    @Test fun foldersRemainVisibleForEveryFilter() {
        listOf("all", "video", "audio", "image", "documents", "other").forEach {
            assertTrue(LocalMediaBrowserFilter.matches(it, "vnd.android.document/directory", true))
        }
    }

    @Test fun recognizesCommonMediaAndDocumentTypes() {
        assertTrue(LocalMediaBrowserFilter.matches("video", "video/mp4", false))
        assertTrue(LocalMediaBrowserFilter.matches("audio", "audio/flac", false))
        assertTrue(LocalMediaBrowserFilter.matches("image", "image/webp", false))
        assertTrue(LocalMediaBrowserFilter.matches("documents", "application/epub+zip", false))
        assertTrue(LocalMediaBrowserFilter.matches("documents", "application/x-7z-compressed", false))
        assertTrue(LocalMediaBrowserFilter.matches("documents", "text/vtt", false))
    }

    @Test fun otherExcludesKnownGroups() {
        assertFalse(LocalMediaBrowserFilter.matches("other", "video/mp4", false))
        assertFalse(LocalMediaBrowserFilter.matches("other", "application/pdf", false))
        assertTrue(LocalMediaBrowserFilter.matches("other", "application/octet-stream", false))
    }
}
