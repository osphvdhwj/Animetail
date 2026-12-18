package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationByteProgressThrottleNegativeTimeTest {
    @Test fun appliesProgressThrottle() {
        assertFalse(LocalFileOperationByteProgress.shouldReport(262144, 0, -1, 0))
        assertFalse(LocalFileOperationByteProgress.shouldReport(262144, 0, 500, -1))
    }
}
