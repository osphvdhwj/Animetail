package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LocalFileOperationRecoveryEmptyHistoryTest {
    @Test fun selectsRelevantWorkManagerRecord() {
        assertNull(LocalFileOperationPolicy.latestRelevantWorkState(emptyList()))
    }
}
