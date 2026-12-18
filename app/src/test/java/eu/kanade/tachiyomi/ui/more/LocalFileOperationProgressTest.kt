package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalFileOperationProgressTest {
    @Test fun fractionIsClampedAndSafeForEmptyOperations() {
        assertEquals(0f, LocalFileOperationProgress.fraction(0, 0), 0.0001f)
        assertEquals(0f, LocalFileOperationProgress.fraction(-3, 10), 0.0001f)
        assertEquals(1f, LocalFileOperationProgress.fraction(12, 10), 0.0001f)
        assertEquals(0.5f, LocalFileOperationProgress.fraction(2, 4), 0.0001f)
    }

    @Test fun summaryNeverDisplaysNegativeOrOverTotalCompletion() {
        assertEquals("Progress: 0 of 5 files", LocalFileOperationProgress.summary(-1, 5))
        assertEquals("Progress: 5 of 5 files", LocalFileOperationProgress.summary(9, 5))
        assertEquals("Progress: 0 of 0 files", LocalFileOperationProgress.summary(3, -1))
    }
}
