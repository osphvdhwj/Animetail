package eu.kanade.tachiyomi.ui.more

/** Checkpoint policy for large SAF child-document cursor scans. */
internal object LocalMediaBrowserScanPolicy {
    const val CHECKPOINT_INTERVAL = 64

    fun shouldYield(processedRows: Int): Boolean =
        processedRows > 0 && processedRows % CHECKPOINT_INTERVAL == 0
}
