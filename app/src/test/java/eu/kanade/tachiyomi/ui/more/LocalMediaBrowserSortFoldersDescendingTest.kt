package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserSortFoldersDescendingTest {
    @Test fun foldersRemainFirstAndFollowDescendingNameOrder() {
        val result = LocalMediaBrowserSort.sort(listOf("file.mp4", "Alpha/", "Zulu/", "Beta.mp4"), { it.endsWith("/") }, { it }, { 1L }, { 1L }, "name_desc")
        assertEquals(listOf("Zulu/", "Alpha/", "file.mp4", "Beta.mp4"), result)
    }
}
