package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationByteProgressThrottleClockRollbackTest {
    @Test fun appliesProgressThrottle() {
        assertFalse(LocalFileOperationByteProgress.shouldReport(262144, 0, 400, 500))
    }
}
