package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalVideoPlaybackQueueAppendTest {
    @Test fun appendPreservesExistingOrderAndDeduplicates() {
        assertEquals(listOf("a", "b", "c"), LocalVideoPlaybackQueue.append(listOf("a", "b"), listOf("b", "c")))
    }

    @Test fun appendDropsBlankEntries() {
        assertEquals(listOf("a", "b"), LocalVideoPlaybackQueue.append(listOf("a", ""), listOf(" ", "b")))
    }
}
