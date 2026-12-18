package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Test

class LocalFileOperationDestinationStateRejectsRunningTest {
    @Test fun rejectsRunning() {
        assertFalse(LocalFileOperationDestinationPolicy.canChangeDestination("running"))
    }
}
