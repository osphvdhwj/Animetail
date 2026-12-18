package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserSortRecentPolicyTest {
    @Test fun recentDestinationStillForcesChronologicalPlaybackOrder() {
        assertEquals("recent", LocalMediaBrowserSortPolicy.effectiveOrder("name_desc", true))
    }
}
