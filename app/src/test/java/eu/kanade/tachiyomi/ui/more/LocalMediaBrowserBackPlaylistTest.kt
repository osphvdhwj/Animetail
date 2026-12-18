package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserBackPlaylistTest {
    @Test fun returnsFromPlaylistContentsToPlaylists() {
        assertEquals(LocalMediaBrowserNavigationPolicy.BackAction.RETURN_TO_PLAYLISTS,
            LocalMediaBrowserNavigationPolicy.backAction(false, false, LocalVideoPage.LIBRARY, false, true, 1))
    }
}