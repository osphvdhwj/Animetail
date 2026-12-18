package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationByteProgressUnknownTotalTest {
    @Test fun validatesByteProgressBehavior() {
        assertEquals(0f, LocalFileOperationByteProgress.fraction(100, -1), 0.0001f); assertEquals(0f, LocalFileOperationByteProgress.fraction(100, 0), 0.0001f)
    }
}
