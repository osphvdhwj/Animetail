package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserGridTileFiveColumnsTest {
 @Test fun keepsCompactDensity() {
  val style = LocalMediaBrowserGridTilePolicy.forColumns(5)
  assertEquals(4f / 3f, style.thumbnailAspectRatio, 0.001f)
  assertEquals(1, style.titleMaxLines)
 }
}