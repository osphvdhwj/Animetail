package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertTrue
import org.junit.Test

class SortMenuSelectedKeyTest {
    @Test
    fun selectsMatchingPersistedKey() { assertTrue(LocalMediaBrowserSortPolicy.isSelectedOrder("name", "name")) }
}
