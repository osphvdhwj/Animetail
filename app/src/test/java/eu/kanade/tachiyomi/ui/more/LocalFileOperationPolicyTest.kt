package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationPolicyTest {
    @Test fun activeAndRetryableStatesAreSeparated() {
        assertTrue(LocalFileOperationPolicy.isActive("queued"))
        assertTrue(LocalFileOperationPolicy.isActive("running"))
        assertFalse(LocalFileOperationPolicy.isActive("failed"))
        assertTrue(LocalFileOperationPolicy.canRetry("interrupted"))
        assertTrue(LocalFileOperationPolicy.canRetry("needs_permission"))
        assertFalse(LocalFileOperationPolicy.canRetry("completed"))
    }

    @Test fun historyCannotBeRemovedWhileWorkOrMoveApprovalIsPending() {
        assertFalse(LocalFileOperationPolicy.canRemoveHistory("running"))
        assertFalse(LocalFileOperationPolicy.canRemoveHistory("awaiting_delete_consent"))
        assertTrue(LocalFileOperationPolicy.canRemoveHistory("completed"))
    }

    @Test fun activeAndMissingWorkRecordsReconcileSafely() {
        assertEquals("queued", LocalFileOperationPolicy.stateAfterWorkObserved("ENQUEUED", "copy"))
        assertEquals("queued", LocalFileOperationPolicy.stateAfterWorkObserved("BLOCKED", "copy"))
        assertEquals("running", LocalFileOperationPolicy.stateAfterWorkObserved("RUNNING", "move"))
        assertEquals("interrupted", LocalFileOperationPolicy.stateAfterWorkObserved(null, "copy"))
    }

    @Test fun finishedWorkMapsToRecoverableJournalStates() {
        assertEquals("cancelled", LocalFileOperationPolicy.stateAfterWorkFinished("CANCELLED", "copy"))
        assertEquals("completed", LocalFileOperationPolicy.stateAfterWorkFinished("SUCCEEDED", "copy"))
        assertEquals("awaiting_delete_consent", LocalFileOperationPolicy.stateAfterWorkFinished("SUCCEEDED", "move"))
        assertEquals("failed", LocalFileOperationPolicy.stateAfterWorkFinished("FAILED", "move"))
        assertNull(LocalFileOperationPolicy.stateAfterWorkFinished("ENQUEUED", "copy"))
    }
}
