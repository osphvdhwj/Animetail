package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalFileOperationNamePolicySanitizeTrimTest {
    @Test fun trimsProviderHostileTrailingCharacters() {
        assertEquals("movie.mp4", LocalFileOperationNamePolicy.sanitize(" movie.mp4... ", "fallback"))
    }

    @Test fun hiddenFileNameUsesWholeNameAsStem() {
        assertEquals(".env (1)", LocalFileOperationNamePolicy.uniqueName(".env", listOf(".env")))
    }
}
