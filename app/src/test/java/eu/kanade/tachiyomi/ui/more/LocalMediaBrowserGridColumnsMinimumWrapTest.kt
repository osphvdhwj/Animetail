package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserGridColumnsMinimumWrapTest {
    @Test
    fun nextFromMinimumSelectsTwo() {
        assertEquals(2, LocalMediaBrowserGridColumns.next(1))
    }
}
