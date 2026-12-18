package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalFileOperationNamePolicySanitizeSeparatorsTest {
    @Test fun separatorsCannotEscapeDestinationDirectory() {
        assertEquals("movie_name_part.mp4", LocalFileOperationNamePolicy.sanitize("movie/name\\part.mp4", "fallback"))
    }
}
