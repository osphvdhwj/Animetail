package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalFileOperationRecoveryUnknownTerminalFallbackTest {
    @Test fun selectsRelevantWorkManagerRecord() {
        assertEquals("UNKNOWN", LocalFileOperationPolicy.latestRelevantWorkState(listOf("UNKNOWN")))
    }
}
