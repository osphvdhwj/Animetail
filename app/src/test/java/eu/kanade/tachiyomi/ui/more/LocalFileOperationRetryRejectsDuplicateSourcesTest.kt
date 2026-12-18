package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Test

class LocalFileOperationRetryRejectsDuplicateSourcesTest {
    private fun operation(
        state: String,
        treeUri: String = "content://com.android.externalstorage.documents/tree/primary%3ADownload",
        sources: String = "content://media/1\ncontent://media/2",
    ) = LocalFileOperationStore.Operation(
        id = "retry-operation",
        type = "copy",
        state = state,
        treeUri = treeUri,
        sourceUris = sources,
        completed = 0,
        total = 2,
        error = null,
        createdAt = 1L,
        updatedAt = 1L,
    )

    @Test fun validatesRetryInput() {
        assertNull(LocalFileOperationRetryPolicy.prepare(operation("failed", sources = "content://media/1\ncontent://media/1")))
    }
}
