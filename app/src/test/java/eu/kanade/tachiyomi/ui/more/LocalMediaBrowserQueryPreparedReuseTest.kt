package eu.kanade.tachiyomi.ui.more
import org.junit.Assert.assertTrue
import org.junit.Test
class LocalMediaBrowserQueryPreparedReuseTest {
 @Test fun onePreparedQueryCanMatchManyDocuments() {
  val query = LocalMediaBrowserQuery.prepare("video mp4")
  assertTrue(query.matches("one", "video/mp4", false))
  assertTrue(query.matches("two", "video/mp4", false))
 }
}