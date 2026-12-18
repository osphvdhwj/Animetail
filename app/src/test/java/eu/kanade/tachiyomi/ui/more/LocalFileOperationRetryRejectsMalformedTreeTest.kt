package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertNull
import org.junit.Test

class LocalFileOperationRetryRejectsMalformedTreeTest {
    private fun operation(treeUri: String, sources: String = "content://media/1\ncontent://media/2") =
        LocalFileOperationStore.Operation(
            id = "retry-operation", type = "copy", state = "failed", treeUri = treeUri,
            sourceUris = sources, completed = 0, total = 2, error = null,
            createdAt = 1L, updatedAt = 1L,
        )

    @Test fun rejectsNonContentTree() {
        assertNull(LocalFileOperationRetryPolicy.prepare(operation("file:///tmp")))
    }

    @Test fun rejectsMalformedSourceUri() {
        assertNull(LocalFileOperationRetryPolicy.prepare(operation(
            "content://com.android.externalstorage.documents/tree/primary%3ADownload",
            "not-a-uri\ncontent://media/2",
        )))
    }
}
