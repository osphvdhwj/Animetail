package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalMediaBrowserSelectionLabelSingleTest {
    @Test fun singleSelectionUsesSingularLabel() {
        assertEquals("1 selected", LocalMediaBrowserUiPolicy.selectionLabel(1))
    }
}
