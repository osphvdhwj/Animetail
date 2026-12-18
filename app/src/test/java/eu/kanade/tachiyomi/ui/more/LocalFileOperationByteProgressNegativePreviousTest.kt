package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationByteProgressNegativePreviousTest {
    @Test fun validatesByteProgressBehavior() {
        assertFalse(LocalFileOperationByteProgress.shouldReport(300000, -1))
    }
}
