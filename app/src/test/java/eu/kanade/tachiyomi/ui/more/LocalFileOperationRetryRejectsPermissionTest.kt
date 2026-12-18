package eu.kanade.tachiyomi.ui.more

import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertEquals
import org.junit.Test

class LocalFileOperationRetryRejectsPermissionTest {
    private fun operation(state: String) = LocalFileOperationStore.Operation(
        id = "retry-operation", type = "copy", state = state,
        treeUri = "content://com.android.externalstorage.documents/tree/primary%3ADownload",
        sourceUris = "content://media/1\ncontent://media/2", completed = 1, total = 2,
        error = null, createdAt = 1L, updatedAt = 1L,
    )

    @Test fun permissionStateRequiresDestinationReplacement() {
        assertNull(LocalFileOperationRetryPolicy.prepare(operation("needs_permission")))
    }

    @Test fun destinationReplacementPreservesValidSourcesAndProgress() {
        val request = LocalFileOperationRetryPolicy.prepareDestination(
            operation("needs_permission"),
            "content://com.android.externalstorage.documents/tree/primary%3AMovies",
        )
        assertNotNull(request)
        assertEquals(2, request?.sourceUris?.size)
    }

    @Test fun rejectsPermissionRetryWithMalformedSourceList() {
        val malformed = operation("needs_permission").copy(sourceUris = "content://media/1\n")
        assertNull(LocalFileOperationRetryPolicy.prepareDestination(
            malformed,
            "content://com.android.externalstorage.documents/tree/primary%3AMovies",
        ))
    }
}
