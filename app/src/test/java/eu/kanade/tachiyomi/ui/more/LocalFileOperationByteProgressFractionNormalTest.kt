package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationByteProgressFractionNormalTest {
    @Test fun validatesByteProgressBehavior() {
        assertEquals(0.5f, LocalFileOperationByteProgress.fraction(50, 100), 0.0001f)
    }
}
