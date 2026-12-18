package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationByteProgressThrottleLargeValuesTest {
    @Test fun appliesProgressThrottle() {
        assertTrue(LocalFileOperationByteProgress.shouldReport(Long.MAX_VALUE, 0, 500, 0))
    }
}
