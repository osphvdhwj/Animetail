package eu.kanade.tachiyomi.ui.more
import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserFolderSummaryLatestDateTest {
 @Test fun picksLatestValidAddedTimestamp() {
  val summary = LocalMediaBrowserFolderSummaryPolicy.summarize(listOf(video("a",12),video("b",42),video("c",-1)))
  assertEquals(42L, summary.latestAddedSeconds)
 }
 private fun video(name:String,date:Long) = LocalVideoItem(Uri.parse("content://media/$name"),name,0,0,null,null,date)
}