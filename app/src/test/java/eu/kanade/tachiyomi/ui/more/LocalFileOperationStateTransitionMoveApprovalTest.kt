package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationStateTransitionMoveApprovalTest {
    @Test fun moveApprovalCanBeAcceptedOrDeclined() {
        assertTrue(LocalFileOperationStateTransitionPolicy.canTransition("awaiting_delete_consent", "completed"))
        assertTrue(LocalFileOperationStateTransitionPolicy.canTransition("awaiting_delete_consent", "deletion_declined"))
    }
}
