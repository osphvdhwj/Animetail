package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertNull
import org.junit.Test

class LocalFileOperationRetryRejectsEmptySourcesTest {
    private fun operation(sources: String, total: Int = 2) = LocalFileOperationStore.Operation(
        id = "retry-operation", type = "copy", state = "failed",
        treeUri = "content://com.android.externalstorage.documents/tree/primary%3ADownload",
        sourceUris = sources, completed = 0, total = total, error = null,
        createdAt = 1L, updatedAt = 1L,
    )

    @Test fun rejectsEmptySources() {
        assertNull(LocalFileOperationRetryPolicy.prepare(operation("", total = 0)))
    }

    @Test fun rejectsWhitespaceOnlySources() {
        assertNull(LocalFileOperationRetryPolicy.prepare(operation("   ")))
    }

    @Test fun rejectsLeadingBlankRecord() {
        assertNull(LocalFileOperationRetryPolicy.prepare(operation("\ncontent://media/1")))
    }
}
