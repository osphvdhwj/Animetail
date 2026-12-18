package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalVideoLibrarySortReverseDateTest {
    @Test fun reverseDateModesKeepMissingDatesLast() {
        val items = listOf("unknown", "older", "newer")
        val result = LocalVideoLibrarySort.sort(
            items = items,
            order = "recent_desc",
            title = { it },
            durationMs = { 1L },
            sizeBytes = { 1L },
            dateAddedSeconds = { if (it == "older") 10L else if (it == "newer") 20L else 0L },
            folderName = { null },
        )
        assertEquals(listOf("older", "newer", "unknown"), result)
    }
}
