package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationStateTransitionRunningTest {
    @Test fun runningCanReachWorkerOutcomes() {
        listOf("needs_permission", "interrupted", "awaiting_delete_consent", "completed", "cancelled", "failed")
            .forEach { assertTrue(LocalFileOperationStateTransitionPolicy.canTransition("running", it)) }
    }
}
