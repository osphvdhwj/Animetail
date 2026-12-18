package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
class LocalMediaBrowserQueryDirectoryTest {
 @Test fun directorySearchUsesItsNameOnly() {
  assertTrue(LocalMediaBrowserQuery.prepare("anime").matches("Anime", "", true))
  assertFalse(LocalMediaBrowserQuery.prepare("video").matches("Anime", "video/mp4", true))
 }
}