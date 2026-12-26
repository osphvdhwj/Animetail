package tachiyomi.domain.history

import java.util.Date
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import tachiyomi.domain.history.interactor.historyRetentionCutoff

class HistoryRetentionPolicyTest {
    @Test
    fun `supported retention periods calculate the exact cutoff`() {
        val now = 2_000_000_000_000L

        assertEquals(Date(now - 30L * DAY_MILLIS), historyRetentionCutoff(30, now))
        assertEquals(Date(now - 60L * DAY_MILLIS), historyRetentionCutoff(60, now))
        assertEquals(Date(now - 90L * DAY_MILLIS), historyRetentionCutoff(90, now))
    }

    @Test
    fun `unsupported retention values do not trigger cleanup`() {
        val now = 2_000_000_000_000L

        listOf(-1, 0, 7, 14, 365).forEach { days ->
            assertNull(historyRetentionCutoff(days, now))
        }
    }

    private companion object {
        const val DAY_MILLIS = 24L * 60L * 60L * 1000L
    }
}
