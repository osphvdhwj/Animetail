package eu.kanade.tachiyomi.data.download.manga

import kotlinx.coroutines.sync.Mutex
import java.util.concurrent.ConcurrentHashMap

/**
 * Serializes filesystem operations for a chapter.
 *
 * A download can perform non-cancellable finalization after its queue entry is removed. Deletion
 * and renaming must wait for that operation to leave the chapter directory before mutating it.
 */
class MangaChapterLocks {

    private val locks = ConcurrentHashMap<Long, Mutex>()

    suspend fun <T> withLock(chapterId: Long, block: suspend () -> T): T {
        val lock = locks.computeIfAbsent(chapterId) { Mutex() }
        lock.lock()
        try {
            return block()
        } finally {
            lock.unlock()
        }
    }

    suspend fun <T> withLocks(chapterIds: Collection<Long>, block: suspend () -> T): T {
        val acquired = mutableListOf<Mutex>()
        try {
            chapterIds.distinct().sorted().forEach { chapterId ->
                val lock = locks.computeIfAbsent(chapterId) { Mutex() }
                lock.lock()
                acquired += lock
            }
            return block()
        } finally {
            acquired.asReversed().forEach(Mutex::unlock)
        }
    }
}
