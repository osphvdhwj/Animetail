package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertFalse
import org.junit.Test
class LocalMediaBrowserSelectionEmptyAllStateTest {
    @Test fun emptyVisibleListIsNotAllSelected() {
        assertFalse(LocalMediaBrowserSelection.isAllSelected(setOf("hidden"), emptyList()))
    }
}