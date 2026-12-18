package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationByteProgressIntervalTest {
    @Test fun validatesByteProgressBehavior() {
        assertTrue(LocalFileOperationByteProgress.shouldReport(262144, 0)); assertFalse(LocalFileOperationByteProgress.shouldReport(262143, 0))
    }
}
