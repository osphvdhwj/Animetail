package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Test

class LocalFileOperationDestinationRejectsDuplicateSourcesTest {
    private val validTree = "content://com.android.externalstorage.documents/tree/primary%3ADownload"

    private fun operation(
        state: String = "needs_permission",
        sources: String = "content://media/1\ncontent://media/2",
        type: String = "copy",
        id: String = "destination-retry",
    ) = LocalFileOperationStore.Operation(
        id = id,
        type = type,
        state = state,
        treeUri = validTree,
        sourceUris = sources,
        completed = 0,
        total = 2,
        error = null,
        createdAt = 1L,
        updatedAt = 1L,
    )

    @Test fun validatesDestinationRecovery() {
        assertNull(LocalFileOperationRetryPolicy.prepareDestination(operation(sources = "content://media/1\\ncontent://media/1"), validTree))
    }
}
