package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationByteProgressLargeValuesTest {
    @Test fun validatesByteProgressBehavior() {
        assertTrue(LocalFileOperationByteProgress.shouldReport(Long.MAX_VALUE, Long.MAX_VALUE - 262144)); assertEquals(1f, LocalFileOperationByteProgress.fraction(Long.MAX_VALUE, Long.MAX_VALUE), 0.0001f)
    }
}
