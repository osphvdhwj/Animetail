package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.*
import org.junit.Test
class LocalMediaBrowserListRowLandscapeTest {
 @Test fun validatesListRowStyle() {
  assertTrue(LocalMediaBrowserListRowPolicy.style().thumbnailWidthDp > LocalMediaBrowserListRowPolicy.style().thumbnailHeightDp)
 }
}
