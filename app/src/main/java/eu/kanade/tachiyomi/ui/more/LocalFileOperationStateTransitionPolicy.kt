package eu.kanade.tachiyomi.ui.more

/** Allowed durable journal transitions. Repeated writes of the current state are idempotent. */
internal object LocalFileOperationStateTransitionPolicy {
    private val transitions = mapOf(
        "queued" to setOf("running", "interrupted", "failed", "cancelled"),
        "running" to setOf("needs_permission", "interrupted", "awaiting_delete_consent", "completed", "cancelled", "failed"),
        "needs_permission" to setOf("running", "interrupted", "failed", "cancelled"),
        "interrupted" to setOf("running", "needs_permission", "failed", "cancelled"),
        "failed" to setOf("running", "cancelled"),
        "cancelled" to setOf("running"),
        "awaiting_delete_consent" to setOf("completed", "deletion_declined", "cancelled"),
        "deletion_declined" to emptySet(),
        "completed" to emptySet(),
    )

    fun canTransition(current: String, next: String): Boolean {
        if (current == next) return current in transitions
        return next in transitions[current].orEmpty()
    }
}
