package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserBackFilePathTest {
    @Test fun movesOneFolderUpInsideSafTree() {
        assertEquals(LocalMediaBrowserNavigationPolicy.BackAction.UP_FILE_PATH,
            LocalMediaBrowserNavigationPolicy.backAction(false, false, LocalVideoPage.FILES, false, false, 2))
    }
}