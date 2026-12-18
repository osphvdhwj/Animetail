package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserSortOldestDescendingTest {
    @Test fun newestKnownTimestampComesFirst() {
        val result = LocalMediaBrowserSort.sort(listOf("old", "new"), { false }, { it }, { 1L }, { if (it == "new") 20L else 10L }, "oldest_desc")
        assertEquals(listOf("new", "old"), result)
    }
}
