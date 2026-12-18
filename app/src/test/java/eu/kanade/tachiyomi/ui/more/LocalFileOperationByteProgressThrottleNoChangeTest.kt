package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationByteProgressThrottleNoChangeTest {
    @Test fun appliesProgressThrottle() {
        assertFalse(LocalFileOperationByteProgress.shouldReport(100, 100, 5000, 0))
    }
}
