package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationStateTransitionCancelledTest {
    @Test fun cancelledOperationCanBeRetried() {
        assertTrue(LocalFileOperationStateTransitionPolicy.canTransition("cancelled", "running"))
    }
}
