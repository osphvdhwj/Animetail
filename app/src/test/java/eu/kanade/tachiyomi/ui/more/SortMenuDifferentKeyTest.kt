package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Test

class SortMenuDifferentKeyTest {
    @Test
    fun doesNotSelectDifferentKey() { assertFalse(LocalMediaBrowserSortPolicy.isSelectedOrder("name", "recent")) }
}
