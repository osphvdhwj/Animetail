package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserCardStatusMarkerSizeTest {
    @Test fun visualTokenIsStable() {
        assertEquals(26f, LocalMediaBrowserCardStatusPolicy.markerSizeDp, 0.001f)
    }
}
