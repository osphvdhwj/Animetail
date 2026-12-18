package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserCardStatusFolderSelectedTest {
 @Test fun selectedFolderDoesNotShowFolderMarker() { assertEquals(LocalMediaBrowserCardStatusPolicy.Marker.SELECTED, LocalMediaBrowserCardStatusPolicy.marker(true, true)) }
}