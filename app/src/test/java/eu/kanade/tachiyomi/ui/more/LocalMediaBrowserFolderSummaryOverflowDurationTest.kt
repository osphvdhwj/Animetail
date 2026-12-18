package eu.kanade.tachiyomi.ui.more
import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserFolderSummaryOverflowDurationTest {
 @Test fun saturatesDurationAtLongMaximum() {
  val summary = LocalMediaBrowserFolderSummaryPolicy.summarize(listOf(video("a",Long.MAX_VALUE),video("b",1)))
  assertEquals(Long.MAX_VALUE, summary.totalDurationMs)
 }
 private fun video(name:String,duration:Long) = LocalVideoItem(Uri.parse("content://media/$name"),name,duration,0,null,null,0)
}