package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationByteProgressThrottleFastStreamTest {
    @Test fun appliesProgressThrottle() {
        assertTrue(LocalFileOperationByteProgress.shouldReport(262144, 0, 500, 0))
        assertFalse(LocalFileOperationByteProgress.shouldReport(262144, 0, 499, 0))
    }
}
