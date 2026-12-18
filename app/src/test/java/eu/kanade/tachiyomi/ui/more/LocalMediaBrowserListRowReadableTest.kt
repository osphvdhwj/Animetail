package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.*
import org.junit.Test
class LocalMediaBrowserListRowReadableTest {
 @Test fun validatesListRowStyle() {
  assertTrue(LocalMediaBrowserListRowPolicy.style().thumbnailHeightDp >= 56)
 }
}
