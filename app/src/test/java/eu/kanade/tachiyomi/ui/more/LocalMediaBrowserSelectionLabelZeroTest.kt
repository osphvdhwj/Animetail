package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserSelectionLabelZeroTest {
    @Test fun emptySelectionHasNoLabel() {
        assertEquals("", LocalMediaBrowserUiPolicy.selectionLabel(0))
    }
}
