package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserBackFolderTest {
    @Test fun returnsFromFolderContentsToHome() {
        assertEquals(LocalMediaBrowserNavigationPolicy.BackAction.UP_FOLDER,
            LocalMediaBrowserNavigationPolicy.backAction(false, false, LocalVideoPage.LIBRARY, true, false, 1))
    }
}