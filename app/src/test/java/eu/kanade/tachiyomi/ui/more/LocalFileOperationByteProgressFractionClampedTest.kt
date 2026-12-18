package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationByteProgressFractionClampedTest {
    @Test fun validatesByteProgressBehavior() {
        assertEquals(1f, LocalFileOperationByteProgress.fraction(150, 100), 0.0001f); assertEquals(0f, LocalFileOperationByteProgress.fraction(-10, 100), 0.0001f)
    }
}
