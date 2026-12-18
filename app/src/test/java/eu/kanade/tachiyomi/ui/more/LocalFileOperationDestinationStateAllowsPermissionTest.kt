package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertTrue
import org.junit.Test

class LocalFileOperationDestinationStateAllowsPermissionTest {
    @Test fun permissionBlockedOperationCanChangeDestination() {
        assertTrue(LocalFileOperationDestinationPolicy.canChangeDestination("needs_permission"))
    }
}
