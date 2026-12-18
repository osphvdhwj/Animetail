package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Test

class LocalFileOperationDestinationStateRejectsQueuedTest {
    @Test fun rejectsQueued() {
        assertFalse(LocalFileOperationDestinationPolicy.canChangeDestination("queued"))
    }
}
