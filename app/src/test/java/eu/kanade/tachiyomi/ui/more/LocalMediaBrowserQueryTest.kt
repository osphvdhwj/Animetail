package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalMediaBrowserQueryTest {
    @Test fun preparedSearchMatchesNamesAndMimeTypes() {
        assertTrue(LocalMediaBrowserQuery.prepare("VIDEO").matches("clip", "video/mp4", false))
        assertTrue(LocalMediaBrowserQuery.prepare("ANIME").matches("Anime Folder", "", true))
    }
    @Test fun blankQueryMatchesAndMimeDoesNotLeakIntoFolderSearch() {
        assertTrue(LocalMediaBrowserQuery.prepare("  ").matches("Folder", "", true))
        assertFalse(LocalMediaBrowserQuery.prepare("video").matches("Folder", "video/directory", true))
    }
    @Test fun everyTokenMustMatch() {
        assertTrue(LocalMediaBrowserQuery.prepare("anime mp4").matches("Anime clip", "video/mp4", false))
        assertFalse(LocalMediaBrowserQuery.prepare("anime mkv").matches("Anime clip", "video/mp4", false))
    }
}