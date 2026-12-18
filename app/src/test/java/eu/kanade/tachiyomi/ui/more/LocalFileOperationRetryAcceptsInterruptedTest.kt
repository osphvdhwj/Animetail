package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class LocalFileOperationRetryAcceptsInterruptedTest {
    private fun operation(
        state: String,
        sources: String = "content://media/1\ncontent://media/2",
        total: Int = 2,
        completed: Int = 0,
    ) = LocalFileOperationStore.Operation(
        id = "retry-operation", type = "copy", state = state,
        treeUri = "content://com.android.externalstorage.documents/tree/primary%3ADownload",
        sourceUris = sources, completed = completed, total = total, error = null,
        createdAt = 1L, updatedAt = 1L,
    )

    @Test fun validatesRetryInput() {
        assertNotNull(LocalFileOperationRetryPolicy.prepare(operation("interrupted")))
    }

    @Test fun rejectsBlankLineInsteadOfSilentlyDroppingIt() {
        assertNull(LocalFileOperationRetryPolicy.prepare(operation("interrupted", "content://media/1\n\ncontent://media/2")))
    }

    @Test fun rejectsProgressOutsideSourceCount() {
        assertNull(LocalFileOperationRetryPolicy.prepare(operation("interrupted", completed = 3)))
    }
}
