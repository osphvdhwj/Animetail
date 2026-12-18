package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationStateTransitionTerminalTest {
    @Test fun terminalStatesCannotRegressAndUnknownStatesAreRejected() {
        assertTrue(LocalFileOperationStateTransitionPolicy.canTransition("completed", "completed"))
        assertTrue(LocalFileOperationStateTransitionPolicy.canTransition("deletion_declined", "deletion_declined"))
        assertFalse(LocalFileOperationStateTransitionPolicy.canTransition("completed", "running"))
        assertFalse(LocalFileOperationStateTransitionPolicy.canTransition("deletion_declined", "running"))
        assertFalse(LocalFileOperationStateTransitionPolicy.canTransition("unknown", "running"))
    }
}
