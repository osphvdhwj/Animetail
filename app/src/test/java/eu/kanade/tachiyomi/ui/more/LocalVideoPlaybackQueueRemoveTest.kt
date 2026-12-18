package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalVideoPlaybackQueueRemoveTest {
    @Test fun removeSupportsMultipleIndicesAndPreservesRemainingOrder() {
        assertEquals(listOf("b", "d"), LocalVideoPlaybackQueue.remove(listOf("a", "b", "c", "d"), setOf(0, 2)))
    }

    @Test fun emptyRemovalSetKeepsQueue() {
        val queue = listOf("a", "b")
        assertEquals(queue, LocalVideoPlaybackQueue.remove(queue, emptySet()))
    }
}
