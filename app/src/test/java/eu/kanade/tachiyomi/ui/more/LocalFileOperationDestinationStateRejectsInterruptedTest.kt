package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Test

class LocalFileOperationDestinationStateRejectsInterruptedTest {
    @Test fun rejectsInterrupted() {
        assertFalse(LocalFileOperationDestinationPolicy.canChangeDestination("interrupted"))
    }
}
