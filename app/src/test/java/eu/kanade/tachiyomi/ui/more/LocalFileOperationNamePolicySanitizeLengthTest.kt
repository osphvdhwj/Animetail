package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalFileOperationNamePolicySanitizeLengthTest {
    @Test fun namesAreBounded() {
        assertEquals(240, LocalFileOperationNamePolicy.sanitize("x".repeat(300), "fallback").length)
    }
}
