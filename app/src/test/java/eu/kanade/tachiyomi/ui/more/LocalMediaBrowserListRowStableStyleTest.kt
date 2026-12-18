package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.*
import org.junit.Test
class LocalMediaBrowserListRowStableStyleTest {
 @Test fun validatesListRowStyle() {
  assertEquals(LocalMediaBrowserListRowPolicy.style(), LocalMediaBrowserListRowPolicy.style())
 }
}
