package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalFileOperationRecoveryFallsBackToLatestTerminalTest {
    @Test fun selectsRelevantWorkManagerRecord() {
        assertEquals("FAILED", LocalFileOperationPolicy.latestRelevantWorkState(listOf("SUCCEEDED", "FAILED")))
    }
}
