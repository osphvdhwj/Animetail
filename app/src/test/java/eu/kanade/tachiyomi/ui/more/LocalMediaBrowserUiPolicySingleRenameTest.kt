package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertTrue
import org.junit.Test

class LocalMediaBrowserUiPolicySingleRenameTest {
    @Test fun allowsRenameForOneSupportedItem() {
        assertTrue(LocalMediaBrowserUiPolicy.selectionActions(1, true).canRename)
    }
}
