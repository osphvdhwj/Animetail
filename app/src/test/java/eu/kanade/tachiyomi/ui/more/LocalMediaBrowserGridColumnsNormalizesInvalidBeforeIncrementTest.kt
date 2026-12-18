package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserGridColumnsNormalizesInvalidBeforeIncrementTest {
    @Test
    fun nextNormalizesInvalidCurrentValue() {
        assertEquals(2, LocalMediaBrowserGridColumns.next(99))
    }
}
