package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Test

class LocalFileOperationDestinationStateRejectsMoveApprovalTest {
    @Test fun rejectsAwaitingDeleteConsent() {
        assertFalse(LocalFileOperationDestinationPolicy.canChangeDestination("awaiting_delete_consent"))
    }
}
