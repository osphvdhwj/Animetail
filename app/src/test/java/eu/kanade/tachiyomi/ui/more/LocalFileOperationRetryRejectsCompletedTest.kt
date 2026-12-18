package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertNull
import org.junit.Test

class LocalFileOperationRetryRejectsCompletedTest {
    private fun operation(state: String) = LocalFileOperationStore.Operation(
        id = "retry-operation", type = "copy", state = state,
        treeUri = "content://com.android.externalstorage.documents/tree/primary%3ADownload",
        sourceUris = "content://media/1\ncontent://media/2", completed = 2, total = 2,
        error = null, createdAt = 1L, updatedAt = 1L,
    )

    @Test fun rejectsCompletedOperation() {
        assertNull(LocalFileOperationRetryPolicy.prepare(operation("completed")))
    }

    @Test fun rejectsAwaitingDeleteApproval() {
        assertNull(LocalFileOperationRetryPolicy.prepare(operation("awaiting_delete_consent")))
    }
}
