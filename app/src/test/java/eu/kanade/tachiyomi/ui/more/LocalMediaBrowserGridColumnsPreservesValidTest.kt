package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserGridColumnsPreservesValidTest {
    @Test
    fun validColumnCountsArePreserved() {
        assertEquals(3, LocalMediaBrowserGridColumns.normalize(3))
    }
}
