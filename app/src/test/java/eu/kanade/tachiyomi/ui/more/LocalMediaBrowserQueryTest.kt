package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalMediaBrowserQueryTest {
    @Test fun matchesNamesAndMimeTypesWithoutCaseSensitivity() {
        assertTrue(LocalMediaBrowserQuery.matches("ANIME", "Anime Folder", "", true))
        assertTrue(LocalMediaBrowserQuery.matches("VIDEO", "clip", "video/mp4", false))
    }

    @Test fun blankQueryMatchesEverythingButMimeDoesNotMatchFolders() {
        assertTrue(LocalMediaBrowserQuery.matches("  ", "Folder", "", true))
        assertFalse(LocalMediaBrowserQuery.matches("video", "Folder", "video/directory", true))
    }

    @Test fun allSearchTokensMustMatchAvailableDocumentMetadata() {
        assertTrue(LocalMediaBrowserQuery.matches("anime mp4", "Anime clip", "video/mp4", false))
        assertFalse(LocalMediaBrowserQuery.matches("anime mkv", "Anime clip", "video/mp4", false))
    }
}
