package eu.kanade.tachiyomi.ui.more
import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserFolderSummaryCountTest {
 @Test fun countsEveryVideo() {
  val summary = LocalMediaBrowserFolderSummaryPolicy.summarize(listOf(video("a",1,2,3), video("b",4,5,6)))
  assertEquals(2, summary.videoCount)
 }
 private fun video(name:String,size:Long,duration:Long,date:Long) = LocalVideoItem(Uri.parse("content://media/$name"),name,duration,size,null,null,date)
}