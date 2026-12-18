package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertNull
import org.junit.Test

class LocalFileOperationRetryRejectsDuplicateSourcesTest {
    private fun operation(sources: String) = LocalFileOperationStore.Operation(
        id = "retry-operation", type = "copy", state = "failed",
        treeUri = "content://com.android.externalstorage.documents/tree/primary%3ADownload",
        sourceUris = sources, completed = 0, total = 2, error = null,
        createdAt = 1L, updatedAt = 1L,
    )

    @Test fun rejectsDuplicateSources() {
        assertNull(LocalFileOperationRetryPolicy.prepare(operation("content://media/1\ncontent://media/1")))
    }

    @Test fun rejectsDuplicateSourcesWithDifferentLineEndings() {
        assertNull(LocalFileOperationRetryPolicy.prepare(operation("content://media/1\ncontent://media/2\n")))
    }
}
