package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationStateTransitionPermissionTest {
    @Test fun permissionBlockedOperationCanResume() {
        assertTrue(LocalFileOperationStateTransitionPolicy.canTransition("needs_permission", "running"))
    }
}
