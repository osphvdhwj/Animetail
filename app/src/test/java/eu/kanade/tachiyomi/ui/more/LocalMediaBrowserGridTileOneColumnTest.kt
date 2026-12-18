package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserGridTileOneColumnTest {
 @Test fun usesWidePreviewAndTwoLineTitle() {
  val style = LocalMediaBrowserGridTilePolicy.forColumns(1)
  assertEquals(16f / 9f, style.thumbnailAspectRatio, 0.001f)
  assertEquals(2, style.titleMaxLines)
 }
}