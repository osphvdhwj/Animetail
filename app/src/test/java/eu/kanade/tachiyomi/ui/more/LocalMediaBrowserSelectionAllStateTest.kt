package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertTrue
import org.junit.Test
class LocalMediaBrowserSelectionAllStateTest {
    @Test fun reportsAllVisibleItemsSelected() {
        assertTrue(LocalMediaBrowserSelection.isAllSelected(setOf("a", "b", "hidden"), listOf("a", "b")))
    }
}