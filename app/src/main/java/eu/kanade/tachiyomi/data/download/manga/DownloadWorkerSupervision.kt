package eu.kanade.tachiyomi.data.download.manga

/**
 * Tracks which WorkManager worker supervises the downloader. A start requested while a worker
 * winds down either reaches that worker or schedules a replacement, never neither.
 */
class DownloadWorkerSupervision {

    class Lease internal constructor()

    private var owner: Lease? = null

    @Synchronized
    fun attach(): Lease = Lease().also { owner = it }

    /** Releases an idle worker unless the downloader was restarted during shutdown. */
    @Synchronized
    fun detachIfIdle(lease: Lease, isRunning: () -> Boolean): Boolean {
        if (owner !== lease) return true
        if (isRunning()) return false
        owner = null
        return true
    }

    /** Returns true only when this lease still owns supervision. */
    @Synchronized
    fun detach(lease: Lease): Boolean {
        if (owner !== lease) return false
        owner = null
        return true
    }

    /** Runs [start] under an existing worker, or returns false when a new worker is needed. */
    @Synchronized
    fun startSupervised(start: () -> Unit): Boolean {
        if (owner == null) return false
        start()
        return true
    }
}
