package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Test

class LocalFileOperationDestinationRejectsWrongStateTest {
    private val validTree = "content://com.android.externalstorage.documents/tree/primary%3ADownload"

    private fun operation(
        state: String = "needs_permission",
        treeUri: String = validTree,
        sources: String = "content://media/1\\ncontent://media/2",
        type: String = "copy",
        id: String = "destination-retry",
    ) = LocalFileOperationStore.Operation(
        id = id,
        type = type,
        state = state,
        treeUri = treeUri,
        sourceUris = sources,
        completed = 0,
        total = 2,
        error = null,
        createdAt = 1L,
        updatedAt = 1L,
    )

    @Test fun validatesDestinationRecovery() {
        assertNull(LocalFileOperationRetryPolicy.prepareDestination(operation(state = "failed"), validTree))
    }
}
