package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserGridColumnsMaximumClampTest {
    @Test
    fun valuesAboveMaximumClampToTen() {
        assertEquals(10, LocalMediaBrowserGridColumns.normalize(11))
    }
}
