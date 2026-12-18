package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalFileOperationRecoveryPrefersNewestActiveTest {
    @Test fun selectsRelevantWorkManagerRecord() {
        assertEquals("RUNNING", LocalFileOperationPolicy.latestRelevantWorkState(listOf("FAILED", "ENQUEUED", "RUNNING")))
    }
}
