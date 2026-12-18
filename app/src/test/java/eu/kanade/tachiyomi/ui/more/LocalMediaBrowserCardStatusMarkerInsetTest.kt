package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserCardStatusMarkerInsetTest {
    @Test fun visualTokenIsStable() {
        assertEquals(8f, LocalMediaBrowserCardStatusPolicy.markerInsetDp, 0.001f)
    }
}
