package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserGridTileMinimumClampTest {
 @Test fun clampsZeroColumnsToOne() {
  assertEquals(1, LocalMediaBrowserGridTilePolicy.forColumns(0).columns)
 }
}