package eu.kanade.tachiyomi.ui.more

/** Cooperative scan checkpoints keep long MediaStore cursor walks responsive to cancellation. */
internal object LocalVideoScanPolicy {
    const val CHECKPOINT_INTERVAL = 128
    fun shouldYield(processedRows: Int): Boolean = processedRows > 0 && processedRows % CHECKPOINT_INTERVAL == 0
}
