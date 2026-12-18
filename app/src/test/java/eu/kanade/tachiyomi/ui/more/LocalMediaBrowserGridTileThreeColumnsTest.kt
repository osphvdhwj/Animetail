package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserGridTileThreeColumnsTest {
 @Test fun switchesToCompactPreviewAndSingleLineTitle() {
  val style = LocalMediaBrowserGridTilePolicy.forColumns(3)
  assertEquals(4f / 3f, style.thumbnailAspectRatio, 0.001f)
  assertEquals(1, style.titleMaxLines)
 }
}