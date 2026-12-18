package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class LocalFileOperationRetryAcceptsFailedTest {
    private fun operation(
        state: String,
        treeUri: String = "content://com.android.externalstorage.documents/tree/primary%3ADownload",
        sources: String = "content://media/1\ncontent://media/2",
        total: Int = 2,
        completed: Int = 0,
    ) = LocalFileOperationStore.Operation(
        id = "retry-operation", type = "copy", state = state, treeUri = treeUri,
        sourceUris = sources, completed = completed, total = total, error = null,
        createdAt = 1L, updatedAt = 1L,
    )

    @Test fun validatesRetryInputAndPreservesSourceOrder() {
        val request = LocalFileOperationRetryPolicy.prepare(operation("failed"))
        assertNotNull(request)
        assertEquals(listOf("content://media/1", "content://media/2"), request?.sourceUris)
    }

    @Test fun rejectsJournalCountMismatch() {
        assertNull(LocalFileOperationRetryPolicy.prepare(operation("failed", total = 3)))
    }

    @Test fun acceptsCompletedCountWithinJournalBounds() {
        assertNotNull(LocalFileOperationRetryPolicy.prepare(operation("failed", completed = 1)))
    }
}
