package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserSortNameDescendingStableTest {
    @Test fun equalNamesKeepStableInputOrder() {
        val result = LocalMediaBrowserSort.sort(listOf("same-1", "same-2"), { false }, { "same" }, { 1L }, { 1L }, "name_desc")
        assertEquals(listOf("same-1", "same-2"), result)
    }
}
