package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Test

class SortMenuBlankOptionTest {
    @Test
    fun blankOptionIsNeverSelected() { assertFalse(LocalMediaBrowserSortPolicy.isSelectedOrder("", "recent")) }
}
