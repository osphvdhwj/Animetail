package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserGridColumnsWrapsAtMaximumTest {
    @Test
    fun nextWrapsFiveToOne() {
        assertEquals(1, LocalMediaBrowserGridColumns.next(5))
    }
}
