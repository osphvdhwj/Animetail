package eu.kanade.tachiyomi.ui.more
import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserFolderSummarySizeTest {
 @Test fun sumsKnownSizesAndIgnoresNegativeValues() {
  val summary = LocalMediaBrowserFolderSummaryPolicy.summarize(listOf(video("a",10),video("b",-5),video("c",7)))
  assertEquals(17L, summary.totalSizeBytes)
 }
 private fun video(name:String,size:Long) = LocalVideoItem(Uri.parse("content://media/$name"),name,0,size,null,null,0)
}