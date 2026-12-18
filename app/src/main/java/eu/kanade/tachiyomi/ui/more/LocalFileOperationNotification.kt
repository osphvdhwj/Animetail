package eu.kanade.tachiyomi.ui.more

/** User-facing notification copy shared by copy and move background work. */
internal object LocalFileOperationNotification {
    fun title(operation: String): String = LocalFileOperationPolicy.title(operation)

    fun preparing(operation: String): String =
        if (operation == LocalVideoCopyWorker.OPERATION_MOVE) "Preparing move" else "Preparing copy"

    fun progress(done: Int, total: Int, current: String): String {
        val safeTotal = total.coerceAtLeast(0)
        val safeDone = done.coerceIn(0, safeTotal)
        return "$safeDone of $safeTotal • $current"
    }
}
