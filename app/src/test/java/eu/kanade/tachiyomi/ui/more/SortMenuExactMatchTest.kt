package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Test

class SortMenuExactMatchTest {
    @Test
    fun partialKeyIsNotSelected() { assertFalse(LocalMediaBrowserSortPolicy.isSelectedOrder("recent_desc", "recent")) }
}
