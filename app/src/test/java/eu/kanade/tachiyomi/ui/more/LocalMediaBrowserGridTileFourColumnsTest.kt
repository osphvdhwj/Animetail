package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserGridTileFourColumnsTest {
 @Test fun keepsCompactDensity() {
  val style = LocalMediaBrowserGridTilePolicy.forColumns(4)
  assertEquals(4f / 3f, style.thumbnailAspectRatio, 0.001f)
  assertEquals(1, style.titleMaxLines)
 }
}