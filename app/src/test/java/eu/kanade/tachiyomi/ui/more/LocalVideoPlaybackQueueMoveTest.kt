package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalVideoPlaybackQueueMoveTest {
    @Test fun moveReordersQueueInBothDirections() {
        assertEquals(listOf("b", "c", "a"), LocalVideoPlaybackQueue.move(listOf("a", "b", "c"), 0, 2))
        assertEquals(listOf("c", "a", "b"), LocalVideoPlaybackQueue.move(listOf("a", "b", "c"), 2, 0))
    }

    @Test fun invalidMoveLeavesQueueUnchanged() {
        val queue = listOf("a", "b")
        assertEquals(queue, LocalVideoPlaybackQueue.move(queue, -1, 1))
        assertEquals(queue, LocalVideoPlaybackQueue.move(queue, 0, 4))
    }
}
