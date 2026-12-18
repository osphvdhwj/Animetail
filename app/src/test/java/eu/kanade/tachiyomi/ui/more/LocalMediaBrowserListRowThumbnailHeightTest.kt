package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.*
import org.junit.Test
class LocalMediaBrowserListRowThumbnailHeightTest {
 @Test fun validatesListRowStyle() {
  assertEquals(64, LocalMediaBrowserListRowPolicy.style().thumbnailHeightDp)
 }
}
