package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalVideoPlaybackQueueSelectionTest {
    @Test fun selectedItemsKeepVisibleSortOrder() {
        assertEquals(
            listOf("third", "first"),
            LocalVideoPlaybackQueue.selectedInVisibleOrder(
                listOf("third", "second", "first"),
                setOf("first", "third"),
            ),
        )
    }

    @Test fun unknownAndDuplicateSelectionsAreIgnored() {
        assertEquals(listOf("a"), LocalVideoPlaybackQueue.selectedInVisibleOrder(listOf("a", "a"), setOf("a", "missing")))
    }
}
