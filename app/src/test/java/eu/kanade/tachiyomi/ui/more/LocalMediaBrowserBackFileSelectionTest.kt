package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserBackFileSelectionTest {
    @Test fun clearsFileSelectionBeforeMovingUp() {
        assertEquals(LocalMediaBrowserNavigationPolicy.BackAction.CLEAR_FILE_SELECTION,
            LocalMediaBrowserNavigationPolicy.backAction(false, true, LocalVideoPage.FILES, false, false, 3))
    }
}