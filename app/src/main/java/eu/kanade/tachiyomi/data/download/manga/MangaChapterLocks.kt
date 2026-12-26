package eu.kanade.tachiyomi.data.download.manga

import kotlinx.coroutines.sync.Mutex
import java.util.concurrent.ConcurrentHashMap

/**
 * Serializes filesystem operations for a chapter.
 *
 * A download can perform non-cancellable finalization after its queue entry is removed. Deletion
 * and renaming must wait for that operation to leave the chapter directory.
 *
 * Lock entries are reference-counted so completed chapter IDs do not accumulate for the lifetime
 * of the downloader. The reference includes both the current holder and every waiter.
 */
class MangaChapterLocks {

    private class LockEntry(val chapterId: Long) {
        val mutex = Mutex()
        var users = 0
    }

    private val registryLock = Any()
    private val locks = mutableMapOf<Long, LockEntry>()

    internal val retainedLockCount: Int
        get() = synchronized(registryLock) { locks.size }

    private fun retain(chapterId: Long): LockEntry = synchronized(registryLock) {
        locks.getOrPut(chapterId) { LockEntry(chapterId) }.also { it.users++ }
    }

    private fun releaseReference(entry: LockEntry) {
        synchronized(registryLock) {
            entry.users--
            if (entry.users == 0 && locks[entry.chapterId] === entry) {
                locks.remove(entry.chapterId)
            }
        }
    }

    private suspend fun acquire(chapterId: Long): LockEntry {
        val entry = retain(chapterId)
        try {
            entry.mutex.lock()
            return entry
        } catch (error: Throwable) {
            releaseReference(entry)
            throw error
        }
    }

    private fun release(entry: LockEntry) {
        entry.mutex.unlock()
        releaseReference(entry)
    }

    suspend fun <T> withLock(chapterId: Long, block: suspend () -> T): T {
        val entry = acquire(chapterId)
        try {
            return block()
        } finally {
            release(entry)
        }
    }

    suspend fun <T> withLocks(chapterIds: Collection<Long>, block: suspend () -> T): T {
        val acquired = mutableListOf<LockEntry>()
        try {
            chapterIds.distinct().sorted().forEach { chapterId ->
                acquired += acquire(chapterId)
            }
            return block()
        } finally {
            acquired.asReversed().forEach(::release)
        }
    }
}
