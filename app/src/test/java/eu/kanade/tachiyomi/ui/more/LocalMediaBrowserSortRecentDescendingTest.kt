package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserSortRecentDescendingTest {
    @Test fun reverseRecentPutsOldestKnownFirst() {
        val result = LocalMediaBrowserSort.sort(listOf("new", "old"), { false }, { it }, { 1L }, { if (it == "new") 20L else 10L }, "recent_desc")
        assertEquals(listOf("old", "new"), result)
    }
}
