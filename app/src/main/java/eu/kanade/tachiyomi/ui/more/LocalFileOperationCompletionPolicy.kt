package eu.kanade.tachiyomi.ui.more

/** Prevents completion records from drifting away from the destination reservation. */
internal object LocalFileOperationCompletionPolicy {
    fun canMarkCompleted(
        alreadyCompleted: Boolean,
        reservedName: String?,
        completedName: String,
    ): Boolean {
        if (completedName.isBlank() || reservedName.isNullOrBlank()) return false
        if (reservedName != completedName) return false
        return true
    }
}
