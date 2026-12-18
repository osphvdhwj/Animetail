package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserSelectionLabelMultipleTest {
    @Test fun multipleSelectionIncludesCount() {
        assertEquals("12 selected", LocalMediaBrowserUiPolicy.selectionLabel(12))
    }
}
