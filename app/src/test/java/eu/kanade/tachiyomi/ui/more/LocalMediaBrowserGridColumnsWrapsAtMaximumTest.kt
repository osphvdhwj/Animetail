package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserGridColumnsWrapsAtMaximumTest {
    @Test
    fun nextWrapsTenToOne() {
        assertEquals(1, LocalMediaBrowserGridColumns.next(10))
    }
}
