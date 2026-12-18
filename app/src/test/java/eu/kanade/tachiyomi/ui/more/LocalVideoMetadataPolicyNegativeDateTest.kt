package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertNull
import org.junit.Test

class LocalVideoMetadataPolicyNegativeDateTest {
    @Test
    fun omitsNegativeTimestamp() {
        assertNull(LocalVideoMetadataPolicy.dateAddedMillis(-1L))
    }
}
