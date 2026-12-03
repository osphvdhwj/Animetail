package eu.kanade.presentation.util

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DataLossToastTest {

    @Test
    fun `max duration is capped at 5 seconds`() {
        assertEquals(5_000L, DataLossToast.MAX_DURATION_MS)
        assertEquals(5_000L, DataLossToast.clampDurationMs(10_000L))
        assertEquals(5_000L, DataLossToast.clampDurationMs(5_000L))
        assertEquals(3_000L, DataLossToast.clampDurationMs(3_000L))
        assertEquals(1_000L, DataLossToast.clampDurationMs(0L))
    }
}
