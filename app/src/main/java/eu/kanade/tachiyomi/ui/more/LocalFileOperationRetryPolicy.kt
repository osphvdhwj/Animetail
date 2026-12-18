package eu.kanade.tachiyomi.ui.more

/** Validates and normalizes a journal entry before it is re-enqueued. */
internal object LocalFileOperationRetryPolicy {
    data class Request(
        val treeUri: String,
        val sourceUris: List<String>,
        val operation: String,
        val operationId: String,
    )

    fun prepareDestination(operation: LocalFileOperationStore.Operation, destinationTreeUri: String): Request? {
        if (!LocalFileOperationDestinationPolicy.canChangeDestination(operation.state)) return null
        val sources = parseSources(operation) ?: return null
        if (!LocalFileOperationRequest.isValid(destinationTreeUri, sources, operation.type, operation.id)) {
            return null
        }
        return Request(destinationTreeUri, sources, operation.type, operation.id)
    }

    fun prepare(operation: LocalFileOperationStore.Operation): Request? {
        if (!LocalFileOperationPolicy.canRetry(operation.state)) return null
        if (operation.state == "needs_permission") return null
        val sources = parseSources(operation) ?: return null
        if (!LocalFileOperationRequest.isValid(operation.treeUri, sources, operation.type, operation.id)) {
            return null
        }
        return Request(operation.treeUri, sources, operation.type, operation.id)
    }

    /**
     * Journal source lists are newline-delimited. Never filter malformed blank records:
     * doing so can silently turn a corrupt operation into a different, smaller request.
     */
    private fun parseSources(operation: LocalFileOperationStore.Operation): List<String>? {
        if (operation.sourceUris.isBlank()) return null
        val sources = operation.sourceUris.split('\n')
        if (sources.any { it.isBlank() }) return null
        if (sources.distinct().size != sources.size) return null
        if (operation.total != sources.size) return null
        if (operation.completed !in 0..operation.total) return null
        return sources
    }
}
