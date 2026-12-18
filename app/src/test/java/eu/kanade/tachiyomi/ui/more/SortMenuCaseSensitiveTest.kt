package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Test

class SortMenuCaseSensitiveTest {
    @Test
    fun keyComparisonIsCaseSensitive() { assertFalse(LocalMediaBrowserSortPolicy.isSelectedOrder("NAME", "name")) }
}
