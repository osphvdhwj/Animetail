package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationByteProgressThrottleSmallDeltaTest {
    @Test fun appliesProgressThrottle() {
        assertFalse(LocalFileOperationByteProgress.shouldReport(1000, 0, 500, 0))
        assertTrue(LocalFileOperationByteProgress.shouldReport(1000, 0, 2000, 0))
    }
}
