package eu.kanade.tachiyomi.data.download

import kotlinx.coroutines.CompletableDeferred
import java.util.concurrent.ConcurrentHashMap

/**
 * Coordinates source-folder operations without serializing downloads from the same source.
 *
 * Download workers hold a read lock for the duration of their filesystem work. Rename/delete
 * operations hold a write lock, waiting for active downloads and preventing new ones from entering.
 * The key is the stable source ID, so it remains unchanged while the source display name changes.
 */
internal class SourceFolderLocks {

    private class Entry {
        val monitor = Any()
        var readers = 0
        var writer = false
        var waitingWriters = 0
        var changed = CompletableDeferred<Unit>()

        fun signalWaiters() {
            val previous = changed
            changed = CompletableDeferred()
            previous.complete(Unit)
        }
    }

    private val entries = ConcurrentHashMap<Long, Entry>()

    suspend fun <T> withReadLock(sourceId: Long, block: suspend () -> T): T {
        val entry = entries.computeIfAbsent(sourceId) { Entry() }
        acquireRead(entry)
        try {
            return block()
        } finally {
            releaseRead(entry)
        }
    }

    suspend fun <T> withWriteLock(sourceId: Long, block: suspend () -> T): T {
        val entry = entries.computeIfAbsent(sourceId) { Entry() }
        acquireWrite(entry)
        try {
            return block()
        } finally {
            releaseWrite(entry)
        }
    }

    private suspend fun acquireRead(entry: Entry) {
        while (true) {
            val waiter = synchronized(entry.monitor) {
                if (!entry.writer && entry.waitingWriters == 0) {
                    entry.readers++
                    null
                } else {
                    entry.changed
                }
            }
            if (waiter == null) return
            waiter.await()
        }
    }

    private fun releaseRead(entry: Entry) {
        synchronized(entry.monitor) {
            check(entry.readers > 0) { "Source read lock released without a matching acquire" }
            entry.readers--
            if (entry.readers == 0) entry.signalWaiters()
        }
    }

    private suspend fun acquireWrite(entry: Entry) {
        synchronized(entry.monitor) { entry.waitingWriters++ }
        var acquired = false
        try {
            while (true) {
                val waiter = synchronized(entry.monitor) {
                    if (!entry.writer && entry.readers == 0) {
                        entry.waitingWriters--
                        entry.writer = true
                        acquired = true
                        null
                    } else {
                        entry.changed
                    }
                }
                if (waiter == null) return
                waiter.await()
            }
        } finally {
            if (!acquired) {
                synchronized(entry.monitor) {
                    entry.waitingWriters--
                    entry.signalWaiters()
                }
            }
        }
    }

    private fun releaseWrite(entry: Entry) {
        synchronized(entry.monitor) {
            check(entry.writer) { "Source write lock released without a matching acquire" }
            entry.writer = false
            entry.signalWaiters()
        }
    }
}
