package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserSelectionInvertPreservesHiddenTest {
    @Test fun leavesSelectionsOutsideVisibleScopeUntouched() {
        assertEquals(setOf("hidden", "b"), LocalMediaBrowserSelection.invertSelection(setOf("hidden", "a"), listOf("a", "b")))
    }
}