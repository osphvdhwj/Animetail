package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserCardStatusVideoTest {
 @Test fun unselectedVideoHasNoStatusMarker() { assertEquals(LocalMediaBrowserCardStatusPolicy.Marker.NONE, LocalMediaBrowserCardStatusPolicy.marker(false, false)) }
}