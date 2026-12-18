package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserCardMetadataBlankTest {
 @Test fun removesBlankLabels() { assertEquals(listOf("1080p"), LocalMediaBrowserCardMetadataPolicy.normalize(listOf("", "  ", "1080p"))) }
}