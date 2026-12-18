package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalFileOperationRecoveryPrefersActiveOverTerminalTest {
    @Test fun selectsRelevantWorkManagerRecord() {
        assertEquals("ENQUEUED", LocalFileOperationPolicy.latestRelevantWorkState(listOf("SUCCEEDED", "ENQUEUED", "FAILED")))
    }
}
