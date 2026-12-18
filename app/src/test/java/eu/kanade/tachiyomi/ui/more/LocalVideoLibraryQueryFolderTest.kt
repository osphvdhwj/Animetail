package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
class LocalVideoLibraryQueryFolderTest {
 @Test fun folderNameParticipatesInSearch() {
  val query = LocalVideoLibraryQuery.prepare("season 3")
  assertTrue(query.matches("Episode 1", "Season 3"))
  assertFalse(query.matches("Season 2 Episode 1", null))
 }
}