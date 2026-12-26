package eu.kanade.tachiyomi.data.download

import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.sync.Mutex

/**
 * Coordinates filesystem operations that can move or mutate a source's download directory.
 *
 * The lock is keyed by stable source ID, not its display name, so it remains the same lock while
 * a source is being renamed. Different sources keep independent locks and can download in parallel.
 */
internal class SourceFolderLocks {

    private val locks = ConcurrentHashMap<Long, Mutex>()

    suspend fun <T> withLock(sourceId: Long, block: suspend () -> T): T {
        val lock = locks.computeIfAbsent(sourceId) { Mutex() }
        lock.lock()
        try {
            return block()
        } finally {
            lock.unlock()
        }
    }
}
