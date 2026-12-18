package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalVideoMetadataPolicyDateAddedMillisTest {
    @Test
    fun convertsPositiveEpochSecondsToMilliseconds() {
        assertEquals(1_700_000_000_000L, LocalVideoMetadataPolicy.dateAddedMillis(1_700_000_000L))
    }
}
