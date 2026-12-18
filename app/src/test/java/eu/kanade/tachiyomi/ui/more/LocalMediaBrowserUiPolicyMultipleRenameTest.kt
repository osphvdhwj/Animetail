package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Test

class LocalMediaBrowserUiPolicyMultipleRenameTest {
    @Test fun hidesRenameForMultipleItems() {
        assertFalse(LocalMediaBrowserUiPolicy.selectionActions(2, true).canRename)
    }
}
