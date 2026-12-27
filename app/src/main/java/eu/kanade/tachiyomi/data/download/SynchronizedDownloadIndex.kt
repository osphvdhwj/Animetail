package eu.kanade.tachiyomi.data.download

/**
 * A small monitor-protected mutable index.
 *
 * Synchronous readers and writers share the same monitor; cache refreshes can atomically replace
 * the complete index while coroutine-level mutexes coordinate asynchronous refresh and persistence.
 */
internal class SynchronizedDownloadIndex<T> {

    private val monitor = Any()
    private var value: T? = null

    fun getOrCreate(factory: () -> T): T = synchronized(monitor) {
        value ?: factory().also { value = it }
    }

    fun <R> read(block: (T) -> R): R = synchronized(monitor) {
        block(checkNotNull(value) { "Download index has not been initialized" })
    }

    fun <R> mutate(block: (T) -> R): R = synchronized(monitor) {
        block(checkNotNull(value) { "Download index has not been initialized" })
    }

    fun replace(newValue: T) {
        synchronized(monitor) {
            value = newValue
        }
    }
}
