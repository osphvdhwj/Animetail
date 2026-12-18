package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalFileOperationNamePolicySanitizeLengthTest {
    @Test fun namesAreBounded() {
        assertEquals(240, LocalFileOperationNamePolicy.sanitize("x".repeat(300), "fallback").length)
        assertEquals(240, LocalFileOperationNamePolicy.uniqueName("x".repeat(300), emptyList()).length)
    }

    @Test fun truncationDoesNotSplitSurrogatePairs() {
        val result = LocalFileOperationNamePolicy.sanitize("a".repeat(239) + "😀", "fallback")
        assertEquals(239, result.length)
        assertEquals(false, result.last().isHighSurrogate())
    }
}
