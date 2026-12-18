package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserSortTest {
    private data class Entry(val name: String, val folder: Boolean, val size: Long, val modified: Long)

    private val entries = listOf(
        Entry("z-video", false, 50, 5),
        Entry("b-folder", true, 0, 1),
        Entry("a-video", false, 100, 10),
        Entry("a-folder", true, 0, 2),
    )

    private fun sorted(order: String) = LocalMediaBrowserSort.sort(
        entries, Entry::folder, Entry::name, Entry::size, Entry::modified, order,
    ).map(Entry::name)

    @Test fun foldersAlwaysComeFirst() {
        assertEquals(listOf("a-folder", "b-folder", "a-video", "z-video"), sorted("name"))
    }

    @Test fun sizeAndRecentSortAreDescendingWithinFiles() {
        assertEquals(listOf("a-folder", "b-folder", "a-video", "z-video"), sorted("size"))
        assertEquals(listOf("a-folder", "b-folder", "a-video", "z-video"), sorted("recent"))
    }

    @Test fun oldestAndSmallestSortAscendingWithoutMovingFoldersBelowFiles() {
        assertEquals(listOf("a-folder", "b-folder", "z-video", "a-video"), sorted("oldest"))
        assertEquals(listOf("a-folder", "b-folder", "z-video", "a-video"), sorted("smallest"))
    }
}
