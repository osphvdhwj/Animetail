package eu.kanade.tachiyomi.ui.more

/** Prevents completion records from drifting away from the destination reservation. */
internal object LocalFileOperationCompletionPolicy {
    fun canMarkCompleted(
        reservedName: String?,
        completedName: String,
    ): Boolean {
        if (completedName.isBlank() || reservedName.isNullOrBlank()) return false
        return reservedName == completedName
    }
}
