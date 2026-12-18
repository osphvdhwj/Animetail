package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalVideoMetadataPolicyMaximumSafeDateTest {
    @Test
    fun acceptsLargestSafeSecondValue() {
        val seconds = Long.MAX_VALUE / 1000L
        assertEquals(seconds * 1000L, LocalVideoMetadataPolicy.dateAddedMillis(seconds))
    }
}
