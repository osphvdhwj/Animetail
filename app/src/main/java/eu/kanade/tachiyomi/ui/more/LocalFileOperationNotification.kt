package eu.kanade.tachiyomi.ui.more

/** User-facing notification copy shared by copy and move background work. */
internal object LocalFileOperationNotification {
    fun title(operation: String): String = LocalFileOperationPolicy.title(operation)

    fun preparing(operation: String): String =
        if (operation == LocalVideoCopyWorker.OPERATION_MOVE) "Preparing move" else "Preparing copy"

    fun progress(done: Int, total: Int, current: String): String =
        "${done.coerceAtLeast(0)} of ${total.coerceAtLeast(0)} • $current"
}
