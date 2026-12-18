package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.*
import org.junit.Test
class LocalMediaBrowserListRowTitleLinesTest {
 @Test fun validatesListRowStyle() {
  assertEquals(2, LocalMediaBrowserListRowPolicy.style().titleMaxLines)
 }
}
