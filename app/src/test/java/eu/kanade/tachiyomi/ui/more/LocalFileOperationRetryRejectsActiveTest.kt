package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertNull
import org.junit.Test

class LocalFileOperationRetryRejectsActiveTest {
    private fun operation(state: String) = LocalFileOperationStore.Operation(
        id = "retry-operation", type = "copy", state = state,
        treeUri = "content://com.android.externalstorage.documents/tree/primary%3ADownload",
        sourceUris = "content://media/1\ncontent://media/2", completed = 0, total = 2,
        error = null, createdAt = 1L, updatedAt = 1L,
    )

    @Test fun rejectsRunningOperation() {
        assertNull(LocalFileOperationRetryPolicy.prepare(operation("running")))
    }

    @Test fun rejectsQueuedOperation() {
        assertNull(LocalFileOperationRetryPolicy.prepare(operation("queued")))
    }
}
