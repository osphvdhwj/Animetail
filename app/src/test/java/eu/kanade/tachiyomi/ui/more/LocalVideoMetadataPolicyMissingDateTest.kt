package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertNull
import org.junit.Test

class LocalVideoMetadataPolicyMissingDateTest {
    @Test
    fun omitsZeroTimestamp() {
        assertNull(LocalVideoMetadataPolicy.dateAddedMillis(0L))
    }
}
