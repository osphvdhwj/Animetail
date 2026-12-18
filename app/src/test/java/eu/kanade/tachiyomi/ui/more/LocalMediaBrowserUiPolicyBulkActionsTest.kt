package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertTrue
import org.junit.Test

class LocalMediaBrowserUiPolicyBulkActionsTest {
    @Test fun keepsBulkActionsAvailableForAnyNonEmptySelection() {
        val actions = LocalMediaBrowserUiPolicy.selectionActions(3, true)
        assertTrue(actions.canCopy && actions.canMove && actions.canEditPlaylist && actions.canDelete)
        assertFalseRename(actions.canRename)
    }

    private fun assertFalseRename(value: Boolean) {
        org.junit.Assert.assertFalse(value)
    }
}
