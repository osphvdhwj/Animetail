package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalVideoPlaybackQueueBuildTest {
    @Test fun currentItemIsFirstAndDuplicatesAreRemoved() {
        assertEquals(
            listOf("current", "next", "later"),
            LocalVideoPlaybackQueue.build("current", listOf("current", "next", "next", "later")),
        )
    }

    @Test fun disabledFollowingQueueKeepsOnlyCurrentItem() {
        assertEquals(listOf("current"), LocalVideoPlaybackQueue.build("current", listOf("next"), false))
    }

    @Test fun blankCurrentItemProducesNoQueue() {
        assertEquals(emptyList<String>(), LocalVideoPlaybackQueue.build("", listOf("next")))
    }
}
