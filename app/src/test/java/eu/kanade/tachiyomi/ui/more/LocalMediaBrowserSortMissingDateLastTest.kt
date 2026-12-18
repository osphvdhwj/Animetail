package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserSortMissingDateLastTest {
    @Test fun descendingDateKeepsUnknownMetadataLast() {
        val result = LocalMediaBrowserSort.sort(listOf("unknown", "known"), { false }, { it }, { 1L }, { if (it == "known") 5L else 0L }, "oldest_desc")
        assertEquals(listOf("known", "unknown"), result)
    }
}
