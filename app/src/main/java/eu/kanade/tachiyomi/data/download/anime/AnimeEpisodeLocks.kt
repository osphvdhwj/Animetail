package eu.kanade.tachiyomi.data.download.anime

import kotlinx.coroutines.sync.Mutex

/**
 * Serializes filesystem operations for an episode.
 *
 * A canceled download can still be finalizing its files. Deletion and renaming must wait for that
 * operation to leave the episode directory. Entries are reference-counted so old episode IDs do
 * not accumulate for the lifetime of the downloader.
 */
class AnimeEpisodeLocks {

    private class LockEntry(val episodeId: Long) {
        val mutex = Mutex()
        var users = 0
    }

    private val registryLock = Any()
    private val locks = mutableMapOf<Long, LockEntry>()

    internal val retainedLockCount: Int
        get() = synchronized(registryLock) { locks.size }

    private fun retain(episodeId: Long): LockEntry = synchronized(registryLock) {
        locks.getOrPut(episodeId) { LockEntry(episodeId) }.also { it.users++ }
    }

    private fun releaseReference(entry: LockEntry) {
        synchronized(registryLock) {
            entry.users--
            if (entry.users == 0 && locks[entry.episodeId] === entry) {
                locks.remove(entry.episodeId)
            }
        }
    }

    private suspend fun acquire(episodeId: Long): LockEntry {
        val entry = retain(episodeId)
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

    suspend fun <T> withLock(episodeId: Long, block: suspend () -> T): T {
        val entry = acquire(episodeId)
        try {
            return block()
        } finally {
            release(entry)
        }
    }

    suspend fun <T> withLocks(episodeIds: Collection<Long>, block: suspend () -> T): T {
        val acquired = mutableListOf<LockEntry>()
        try {
            episodeIds.distinct().sorted().forEach { episodeId ->
                acquired += acquire(episodeId)
            }
            return block()
        } finally {
            acquired.asReversed().forEach(::release)
        }
    }
}
