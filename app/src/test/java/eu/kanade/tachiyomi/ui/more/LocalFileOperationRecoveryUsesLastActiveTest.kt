package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalFileOperationRecoveryUsesLastActiveTest {
    @Test fun selectsRelevantWorkManagerRecord() {
        assertEquals("BLOCKED", LocalFileOperationPolicy.latestRelevantWorkState(listOf("RUNNING", "FAILED", "BLOCKED")))
    }
}
