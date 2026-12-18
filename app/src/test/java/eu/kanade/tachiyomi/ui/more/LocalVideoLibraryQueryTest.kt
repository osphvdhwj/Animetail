package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalVideoLibraryQueryTest {
    @Test fun preparedSearchMatchesTitleAndFolderUsingAllTokens() {
        val search = LocalVideoLibraryQuery.prepare("anime naruto")
        assertTrue(search.matches("Naruto episode 1", "Anime"))
        assertTrue(search.matches("Naruto", "Anime"))
        assertFalse(search.matches("Naruto", "Drama"))
    }
    @Test fun blankSearchMatchesAndSearchIgnoresCase() {
        assertTrue(LocalVideoLibraryQuery.prepare("  ").matches("Any title", null))
        assertTrue(LocalVideoLibraryQuery.prepare("NARUTO").matches("Naruto", null))
    }
    @Test fun legacyEntryPointRemainsCompatible() {
        assertTrue(LocalVideoLibraryQuery.matches("anime", "Episode", "Anime"))
        assertFalse(LocalVideoLibraryQuery.matches("anime drama", "Episode", "Anime"))
    }
}