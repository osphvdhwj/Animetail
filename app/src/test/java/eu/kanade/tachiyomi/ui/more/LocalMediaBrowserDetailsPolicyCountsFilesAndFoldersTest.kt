package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserDetailsPolicyCountsFilesAndFoldersTest {
    @Test fun verifiesSummary() {
        val summary = LocalMediaBrowserDetailsPolicy.summarize(listOf(
            item("folder", directory = true), item("video", size = 120L), item("image", size = 30L),
        ))
        assertEquals(3, summary.itemCount)
        assertEquals(1, summary.folderCount)
        assertEquals(2, summary.fileCount)
    }
    private fun item(name: String, directory: Boolean = false, size: Long = 0L) =
        LocalMediaBrowserDetailItem(name, "video/mp4", directory, size, 0L, "content://$name")
}
