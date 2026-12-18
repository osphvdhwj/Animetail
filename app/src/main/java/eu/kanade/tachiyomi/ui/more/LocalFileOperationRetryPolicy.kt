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
        if (operation.state != "needs_permission") return null
        val sources = operation.sourceUris.lineSequence()
            .filter { it.isNotBlank() }
            .toList()
        if (!LocalFileOperationRequest.isValid(destinationTreeUri, sources, operation.type, operation.id)) {
            return null
        }
        return Request(destinationTreeUri, sources, operation.type, operation.id)
    }

    fun prepare(operation: LocalFileOperationStore.Operation): Request? {
        if (!LocalFileOperationPolicy.canRetry(operation.state)) return null
        if (operation.state == "needs_permission") return null
        val sources = operation.sourceUris.lineSequence()
            .filter { it.isNotBlank() }
            .toList()
        if (!LocalFileOperationRequest.isValid(operation.treeUri, sources, operation.type, operation.id)) {
            return null
        }
        return Request(operation.treeUri, sources, operation.type, operation.id)
    }
}
