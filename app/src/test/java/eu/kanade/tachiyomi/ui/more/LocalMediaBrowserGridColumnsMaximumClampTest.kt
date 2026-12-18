package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserGridColumnsMaximumClampTest {
    @Test
    fun valuesAboveMaximumClampToFive() {
        assertEquals(5, LocalMediaBrowserGridColumns.normalize(9))
    }
}
