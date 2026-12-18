package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.*
import org.junit.Test
class LocalMediaBrowserListRowCompactTest {
 @Test fun validatesListRowStyle() {
  assertTrue(LocalMediaBrowserListRowPolicy.style().thumbnailWidthDp <= 112)
 }
}
