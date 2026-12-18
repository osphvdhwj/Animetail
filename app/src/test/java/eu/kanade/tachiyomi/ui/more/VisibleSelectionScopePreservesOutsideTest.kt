package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class VisibleSelectionScopePreservesOutsideTest {
    @Test fun invertOnlyChangesVisibleItems() {
        val selected = setOf("outside", "visible-a")
        val result = LocalMediaBrowserSelection.invertSelection(selected, listOf("visible-a", "visible-b"))
        assertEquals(setOf("outside", "visible-b"), result)
    }
}
