package eu.kanade.tachiyomi.ui.more

import java.net.URI

/** Pure validation for WorkManager input and journal creation. */
internal object LocalFileOperationRequest {
    fun isValid(
        treeUri: String,
        sourceUris: List<String>,
        operation: String,
        operationId: String,
    ): Boolean {
        if (operation !in setOf(
                LocalVideoCopyWorker.OPERATION_COPY,
                LocalVideoCopyWorker.OPERATION_MOVE,
            )
        ) return false
        if (operationId.isBlank() || !isContentUri(treeUri)) return false
        if (sourceUris.isEmpty() || sourceUris.any { !isContentUri(it) }) return false
        return sourceUris.distinct().size == sourceUris.size
    }

    private fun isContentUri(value: String): Boolean =
        runCatching { URI(value).scheme.equals("content", ignoreCase = true) }.getOrDefault(false)
}
