package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserCardStatusNoneTest {
 @Test fun ordinaryFileHasNoMarker() {
  assertEquals(LocalMediaBrowserCardStatusPolicy.Marker.NONE, LocalMediaBrowserCardStatusPolicy.marker(false, false))
  assertEquals(26f, LocalMediaBrowserCardStatusPolicy.markerSizeDp, 0.001f)
 }
}