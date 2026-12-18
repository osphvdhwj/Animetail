package eu.kanade.tachiyomi.ui.more

/** Defensive progress formatting for old, interrupted, and partially completed journal rows. */
internal object LocalFileOperationProgress {
    fun fraction(completed: Int, total: Int): Float =
        if (total <= 0) 0f else completed.coerceIn(0, total).toFloat() / total.toFloat()

    fun completedCount(completed: Int, total: Int): Int =
        if (total <= 0) 0 else completed.coerceIn(0, total)

    fun summary(completed: Int, total: Int): String =
        "Progress: ${completedCount(completed, total)} of ${total.coerceAtLeast(0)} files"
}
