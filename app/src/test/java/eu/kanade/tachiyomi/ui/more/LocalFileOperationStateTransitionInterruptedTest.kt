package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationStateTransitionInterruptedTest {
    @Test fun interruptedOperationCanResumeOrFinish() {
        assertTrue(LocalFileOperationStateTransitionPolicy.canTransition("running", "interrupted"))
        assertTrue(LocalFileOperationStateTransitionPolicy.canTransition("interrupted", "running"))
        assertTrue(LocalFileOperationStateTransitionPolicy.canTransition("interrupted", "failed"))
        assertTrue(LocalFileOperationStateTransitionPolicy.canTransition("interrupted", "cancelled"))
    }
}
