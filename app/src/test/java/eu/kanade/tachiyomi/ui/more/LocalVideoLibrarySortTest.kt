package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalVideoLibrarySortTest {
    private data class Video(val title: String, val duration: Long, val size: Long, val added: Long, val folder: String?)

    private val videos = listOf(
        Video("Zeta", 120_000, 200, 20, "Drama"),
        Video("Alpha", 60_000, 100, 10, "Anime"),
        Video("Unknown", 0, 0, 0, null),
        Video("Beta", 180_000, 300, 30, "Anime"),
    )

    private fun sort(order: String) = LocalVideoLibrarySort.sort(
        videos, order, Video::title, Video::duration, Video::size, Video::added, Video::folder,
    ).map(Video::title)

    @Test fun supportsAscendingAndDescendingSortModes() {
        assertEquals(listOf("Beta", "Zeta", "Alpha", "Unknown"), sort("recent"))
        assertEquals(listOf("Alpha", "Zeta", "Beta", "Unknown"), sort("oldest"))
        assertEquals(listOf("Alpha", "Beta", "Unknown", "Zeta"), sort("name"))
        assertEquals(listOf("Beta", "Zeta", "Alpha", "Unknown"), sort("duration"))
        assertEquals(listOf("Alpha", "Zeta", "Beta", "Unknown"), sort("shortest"))
        assertEquals(listOf("Beta", "Zeta", "Alpha", "Unknown"), sort("size"))
        assertEquals(listOf("Alpha", "Zeta", "Beta", "Unknown"), sort("smallest"))
    }

    @Test fun folderSortGroupsByFolderThenName() {
        assertEquals(listOf("Alpha", "Beta", "Zeta", "Unknown"), sort("folder"))
    }
}
