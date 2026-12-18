package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalFileOperationNamePolicySanitizeSeparatorsTest {
    @Test fun separatorsCannotEscapeDestinationDirectory() {
        assertEquals("movie_name_part.mp4", LocalFileOperationNamePolicy.sanitize("movie/name\\part.mp4", "fallback"))
    }

    @Test fun generatedSuffixRemainsAPlainFilename() {
        assertEquals("movie_name (1).mp4", LocalFileOperationNamePolicy.uniqueName("movie_name.mp4", listOf("movie_name.mp4")))
    }
}
