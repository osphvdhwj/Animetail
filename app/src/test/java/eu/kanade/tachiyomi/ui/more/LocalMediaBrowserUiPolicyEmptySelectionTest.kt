package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertFalse
import org.junit.Test

class LocalMediaBrowserUiPolicyEmptySelectionTest {
    @Test fun disablesBulkActionsWithoutSelection() {
        val actions = LocalMediaBrowserUiPolicy.selectionActions(0, true)
        assertFalse(actions.canCopy || actions.canRename || actions.canMove || actions.canEditPlaylist || actions.canDelete)
    }
}
