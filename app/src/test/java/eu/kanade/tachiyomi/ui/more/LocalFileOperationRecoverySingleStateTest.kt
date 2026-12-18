package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalFileOperationRecoverySingleStateTest {
    @Test fun selectsRelevantWorkManagerRecord() {
        assertEquals("RUNNING", LocalFileOperationPolicy.latestRelevantWorkState(listOf("RUNNING")))
    }
}
