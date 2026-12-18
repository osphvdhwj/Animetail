package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserBackRootTest {
    @Test fun exitsOnlyFromPrimaryRootDestination() {
        assertEquals(LocalMediaBrowserNavigationPolicy.BackAction.EXIT_SCREEN,
            LocalMediaBrowserNavigationPolicy.backAction(false, false, LocalVideoPage.FOLDERS, false, false, 1))
    }
}