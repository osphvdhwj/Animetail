package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserCardStatusSelectedTest {
 @Test fun selectionTakesPriorityOverFolderMarker() {
  assertEquals(LocalMediaBrowserCardStatusPolicy.Marker.SELECTED, LocalMediaBrowserCardStatusPolicy.marker(true, true))
  assertEquals(0.12f, LocalMediaBrowserCardStatusPolicy.selectionScrimAlpha, 0.001f)
 }
 @Test fun selectedVideoUsesSelectionMarker() {
  assertEquals(LocalMediaBrowserCardStatusPolicy.Marker.SELECTED, LocalMediaBrowserCardStatusPolicy.marker(true, false))
 }
}