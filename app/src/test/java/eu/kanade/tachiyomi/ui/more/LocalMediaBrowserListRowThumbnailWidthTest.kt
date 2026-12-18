package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.*
import org.junit.Test
class LocalMediaBrowserListRowThumbnailWidthTest {
 @Test fun validatesListRowStyle() {
  assertEquals(104, LocalMediaBrowserListRowPolicy.style().thumbnailWidthDp)
 }
}
