package eu.kanade.tachiyomi.ui.more
import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Test
class LocalMediaBrowserFolderSummaryEmptyTest {
 @Test fun emptyFolderHasZeroSummary() {
  assertEquals(LocalMediaBrowserFolderSummaryPolicy.Summary(0,0,0,0), LocalMediaBrowserFolderSummaryPolicy.summarize(emptyList()))
 }
}