package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationStateTransitionFailedTest {
    @Test fun failedOperationCanBeRetried() {
        assertTrue(LocalFileOperationStateTransitionPolicy.canTransition("failed", "running"))
    }
}
