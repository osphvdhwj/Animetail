package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalFileOperationNamePolicySanitizeBlankTest {
    @Test fun blankAndDotNamesUseFallback() {
        assertEquals("fallback.mp4", LocalFileOperationNamePolicy.sanitize("   ... ", "fallback.mp4"))
        assertEquals("fallback.mp4", LocalFileOperationNamePolicy.sanitize("..", "fallback.mp4"))
    }

    @Test fun oversizedFallbackIsAlsoBounded() {
        assertEquals(240, LocalFileOperationNamePolicy.sanitize(null, "f".repeat(300)).length)
    }
}
