package eu.kanade.tachiyomi.ui.more

import java.net.URI

/** Pure validation for WorkManager input and journal creation. */
internal object LocalFileOperationRequest {
    /**
     * Parse WorkManager's string array without normalizing away invalid entries.
     *
     * In particular, duplicate source URIs must remain visible to validation: silently
     * applying distinct() can turn a malformed request into a different operation.
     */
    fun parseSourceUris(values: Array<out String?>?): List<String>? {
        if (values.isNullOrEmpty()) return null
        val sources = values.map { value ->
            value?.takeIf { it.isNotBlank() } ?: return null
        }
        if (sources.any { !isContentUri(it) }) return null
        if (sources.distinct().size != sources.size) return null
        return sources
    }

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
