package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Test

class LocalFileOperationDestinationStateRejectsCompletedTest {
    @Test fun rejectsCompleted() {
        assertFalse(LocalFileOperationDestinationPolicy.canChangeDestination("completed"))
    }
}
