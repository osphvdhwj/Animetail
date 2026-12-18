package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserGridColumnsNextIncrementsTest {
    @Test
    fun nextIncrementsWithinRange() {
        assertEquals(4, LocalMediaBrowserGridColumns.next(3))
    }
}
