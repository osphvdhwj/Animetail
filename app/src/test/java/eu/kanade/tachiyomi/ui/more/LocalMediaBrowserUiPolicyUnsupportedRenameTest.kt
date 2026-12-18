package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Test

class LocalMediaBrowserUiPolicyUnsupportedRenameTest {
    @Test fun hidesRenameWhenProviderCannotRename() {
        assertFalse(LocalMediaBrowserUiPolicy.selectionActions(1, false).canRename)
    }
}
