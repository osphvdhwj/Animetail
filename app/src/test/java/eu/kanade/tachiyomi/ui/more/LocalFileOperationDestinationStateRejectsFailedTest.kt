package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Test

class LocalFileOperationDestinationStateRejectsFailedTest {
    @Test fun rejectsFailed() {
        assertFalse(LocalFileOperationDestinationPolicy.canChangeDestination("failed"))
    }
}
