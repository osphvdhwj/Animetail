package eu.kanade.tachiyomi.data.download

import eu.kanade.tachiyomi.data.download.manga.MangaChapterLocks
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.jupiter.api.Assertions.assertEquals\nimport org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class MangaChapterLocksTest {

    @Test
    fun `deletion waits until the chapter download releases its filesystem lock`() = runBlocking {
        val locks = MangaChapterLocks()
        val downloadEntered = CompletableDeferred<Unit>()
        val finishDownload = CompletableDeferred<Unit>()
        val deletionEntered = CompletableDeferred<Unit>()

        val download = async {
            locks.withLock(42L) {
                downloadEntered.complete(Unit)
                finishDownload.await()
            }
        }
        downloadEntered.await()

        val deletion = async {
            locks.withLock(42L) {
                deletionEntered.complete(Unit)
            }
        }
        yield()

        assertFalse(deletionEntered.isCompleted)
        finishDownload.complete(Unit)
        download.await()
        deletion.await()
        assertTrue(deletionEntered.isCompleted)
    }

    @Test
    fun `different chapters can be processed concurrently`() = runBlocking {
        val locks = MangaChapterLocks()
        val firstEntered = CompletableDeferred<Unit>()
        val secondEntered = CompletableDeferred<Unit>()

        val first = async {
            locks.withLock(1L) { firstEntered.complete(Unit) }
        }
        val second = async {
            locks.withLock(2L) { secondEntered.complete(Unit) }
        }

        firstEntered.await()
        secondEntered.await()
        first.await()
        second.await()
    }
}
