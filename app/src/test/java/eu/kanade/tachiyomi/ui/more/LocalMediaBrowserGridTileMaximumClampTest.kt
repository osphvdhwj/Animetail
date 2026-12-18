package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserGridTileMaximumClampTest {
 @Test fun clampsExcessColumnsToFive() {
  assertEquals(5, LocalMediaBrowserGridTilePolicy.forColumns(9).columns)
 }
}