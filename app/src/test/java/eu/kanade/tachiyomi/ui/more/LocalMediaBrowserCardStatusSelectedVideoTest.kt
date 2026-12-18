package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserCardStatusSelectedVideoTest {
 @Test fun selectedVideoShowsSelectionMarker() { assertEquals(LocalMediaBrowserCardStatusPolicy.Marker.SELECTED, LocalMediaBrowserCardStatusPolicy.marker(true, false)) }
}