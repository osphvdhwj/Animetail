package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserCardStatusFolderTest {
 @Test fun unselectedFolderShowsFolderMarker() {
  assertEquals(LocalMediaBrowserCardStatusPolicy.Marker.FOLDER, LocalMediaBrowserCardStatusPolicy.marker(false, true))
  assertEquals(8f, LocalMediaBrowserCardStatusPolicy.markerInsetDp, 0.001f)
 }
}