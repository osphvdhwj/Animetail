package eu.kanade.tachiyomi.ui.more
import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserFolderSummaryDurationTest {
 @Test fun sumsDurationsWithoutNegativeValues() {
  val summary = LocalMediaBrowserFolderSummaryPolicy.summarize(listOf(video("a",100),video("b",-10),video("c",50)))
  assertEquals(150L, summary.totalDurationMs)
 }
 private fun video(name:String,duration:Long) = LocalVideoItem(Uri.parse("content://media/$name"),name,duration,0,null,null,0)
}