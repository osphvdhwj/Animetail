package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationByteProgressThrottleSlowLargeDeltaTest {
    @Test fun appliesProgressThrottle() {
        assertFalse(LocalFileOperationByteProgress.shouldReport(1024 * 1024, 0, 100, 0))
        assertTrue(LocalFileOperationByteProgress.shouldReport(1024 * 1024, 0, 500, 0))
    }
}
