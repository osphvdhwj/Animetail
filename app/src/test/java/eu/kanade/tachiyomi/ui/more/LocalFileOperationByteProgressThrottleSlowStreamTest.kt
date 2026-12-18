package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationByteProgressThrottleSlowStreamTest {
    @Test fun appliesProgressThrottle() {
        assertFalse(LocalFileOperationByteProgress.shouldReport(100, 0, 1999, 0))
        assertTrue(LocalFileOperationByteProgress.shouldReport(100, 0, 2000, 0))
    }
}
