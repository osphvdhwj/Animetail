package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalFileOperationNamePolicySanitizeControlsTest {
    @Test fun controlCharactersAreReplaced() {
        assertEquals("a_b_c.mp4", LocalFileOperationNamePolicy.sanitize("a\u0000b\u001fc.mp4", "fallback"))
    }

    @Test fun truncationPreservesSupplementaryCharactersAtBoundary() {
        val result = LocalFileOperationNamePolicy.sanitize("x".repeat(238) + "😀z", "fallback")
        assertEquals("😀", result.takeLast(2))
    }
}
