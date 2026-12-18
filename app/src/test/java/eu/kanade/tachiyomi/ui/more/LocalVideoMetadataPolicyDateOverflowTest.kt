package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertNull
import org.junit.Test

class LocalVideoMetadataPolicyDateOverflowTest {
    @Test
    fun rejectsSecondsThatWouldOverflowMilliseconds() {
        assertNull(LocalVideoMetadataPolicy.dateAddedMillis(Long.MAX_VALUE))
    }
}
