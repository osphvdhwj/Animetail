package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserSortNameDescendingTest {
    @Test fun filesUseReverseCaseInsensitiveNameOrder() {
        val result = LocalMediaBrowserSort.sort(listOf("alpha", "Charlie", "bravo"), { false }, { it }, { 1L }, { 1L }, "name_desc")
        assertEquals(listOf("Charlie", "bravo", "alpha"), result)
    }
}
