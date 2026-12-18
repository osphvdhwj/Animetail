package eu.kanade.tachiyomi.ui.more

/** Central state rules for the durable local file-operation journal and its UI. */
internal object LocalFileOperationPolicy {
    fun isActive(state: String): Boolean = state == "queued" || state == "running"

    fun needsDestination(state: String): Boolean = state == "needs_permission"

    fun awaitsDeleteApproval(state: String): Boolean = state == "awaiting_delete_consent"

    fun canRetry(state: String): Boolean = state in setOf(
        "interrupted",
        "needs_permission",
        "failed",
        "cancelled",
    )

    fun canRemoveHistory(state: String): Boolean =
        !isActive(state) && !awaitsDeleteApproval(state)

    fun title(operation: String): String = when (operation) {
        LocalVideoCopyWorker.OPERATION_MOVE -> "Moving files"
        else -> "Copying files"
    }

    /**
     * WorkManager can return historical terminal records alongside a retried request.
     * Choose the newest active record when one exists; otherwise use the newest record.
     */
    fun latestRelevantWorkState(states: List<String>): String? =
        states.lastOrNull { it == "RUNNING" || it == "ENQUEUED" || it == "BLOCKED" }
            ?: states.lastOrNull()

    /** Maps active, missing, and finished WorkManager records into durable journal states. */
    fun stateAfterWorkObserved(workState: String?, operation: String): String = when (workState) {
        "ENQUEUED", "BLOCKED" -> "queued"
        "RUNNING" -> "running"
        "SUCCEEDED", "FAILED", "CANCELLED" ->
            workState?.let { stateAfterWorkFinished(it, operation) } ?: "interrupted"
        else -> "interrupted"
    }

    /** Maps a finished WorkManager state back into the durable operation state. */
    fun stateAfterWorkFinished(workState: String, operation: String): String? = when (workState) {
        "CANCELLED" -> "cancelled"
        "SUCCEEDED" -> if (operation == LocalVideoCopyWorker.OPERATION_MOVE) {
            "awaiting_delete_consent"
        } else {
            "completed"
        }
        "FAILED" -> "failed"
        else -> null
    }
}
