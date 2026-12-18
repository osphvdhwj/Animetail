package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertTrue
import org.junit.Test
class LocalVideoLibraryQueryPreparedReuseTest {
 @Test fun onePreparedQueryCanMatchManyRows() {
  val query = LocalVideoLibraryQuery.prepare("season 2")
  assertTrue(query.matches("Episode 01", "Season 2"))
  assertTrue(query.matches("Episode 02", "Season 2"))
 }
}