package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserBackSelectionPriorityTest {
    @Test fun selectionIsClearedBeforeLeavingCurrentDestination() {
        assertEquals(LocalMediaBrowserNavigationPolicy.BackAction.CLEAR_VIDEO_SELECTION,
            LocalMediaBrowserNavigationPolicy.backAction(true, true, LocalVideoPage.FILES, false, false, 3))
    }
}