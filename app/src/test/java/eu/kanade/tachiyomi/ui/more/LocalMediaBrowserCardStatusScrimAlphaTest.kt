package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserCardStatusScrimAlphaTest {
    @Test fun visualTokenIsStable() {
        assertEquals(0.12f, LocalMediaBrowserCardStatusPolicy.selectionScrimAlpha, 0.001f)
    }
}
