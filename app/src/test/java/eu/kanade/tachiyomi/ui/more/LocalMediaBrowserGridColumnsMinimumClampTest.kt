package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserGridColumnsMinimumClampTest {
    @Test
    fun valuesBelowMinimumClampToOne() {
        assertEquals(1, LocalMediaBrowserGridColumns.normalize(-3))
    }
}
