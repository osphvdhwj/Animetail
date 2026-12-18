package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalVideoLibrarySortNameDescendingTest {
    @Test fun nameDescendingUsesReverseCaseInsensitiveOrder() {
        val result = LocalVideoLibrarySort.sort(
            items = listOf("alpha", "Charlie", "bravo"),
            order = "name_desc",
            title = { it },
            durationMs = { 1L },
            sizeBytes = { 1L },
            dateAddedSeconds = { 1L },
            folderName = { null },
        )
        assertEquals(listOf("Charlie", "bravo", "alpha"), result)
    }
}
