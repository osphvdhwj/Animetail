package eu.kanade.tachiyomi.ui.more
import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserFolderSummaryOverflowSizeTest {
 @Test fun saturatesSizeAtLongMaximum() {
  val summary = LocalMediaBrowserFolderSummaryPolicy.summarize(listOf(video("a",Long.MAX_VALUE),video("b",1)))
  assertEquals(Long.MAX_VALUE, summary.totalSizeBytes)
 }
 private fun video(name:String,size:Long) = LocalVideoItem(Uri.parse("content://media/$name"),name,0,size,null,null,0)
}