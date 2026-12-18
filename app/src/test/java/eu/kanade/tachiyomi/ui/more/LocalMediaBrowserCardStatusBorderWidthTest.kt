package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserCardStatusBorderWidthTest {
    @Test fun visualTokenIsStable() {
        assertEquals(2f, LocalMediaBrowserCardStatusPolicy.selectionBorderWidthDp, 0.001f)
    }
}
