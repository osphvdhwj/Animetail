package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalVideoLibraryQueryTest {
    @Test fun searchMatchesTitleAndFolderUsingAllTokens() {
        assertTrue(LocalVideoLibraryQuery.matches("anime naruto", "Naruto episode 1", "Anime"))
        assertTrue(LocalVideoLibraryQuery.matches("drama zeta", "Zeta", "Drama"))
        assertFalse(LocalVideoLibraryQuery.matches("anime drama", "Naruto", "Anime"))
    }

    @Test fun blankSearchMatchesAndSearchIgnoresCase() {
        assertTrue(LocalVideoLibraryQuery.matches("  ", "Any title", null))
        assertTrue(LocalVideoLibraryQuery.matches("NARUTO", "Naruto", null))
    }
}
