package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationStateTransitionQueuedTest {
    @Test fun queuedCanStartOrTerminateBeforeStarting() {
        assertTrue(LocalFileOperationStateTransitionPolicy.canTransition("queued", "running"))
        assertTrue(LocalFileOperationStateTransitionPolicy.canTransition("queued", "cancelled"))
        assertTrue(LocalFileOperationStateTransitionPolicy.canTransition("queued", "failed"))
    }
}
