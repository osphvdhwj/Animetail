package eu.kanade.tachiyomi.ui.player.utils

import java.util.concurrent.CountDownLatch
import java.util.concurrent.ConcurrentLinkedQueue
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ThumbnailTileCacheTest {

    @Test
    fun `access order retains recently read tile and evicts least recently used entry`() {
        val cache = ThumbnailTileCache<Int, String>(maxEntries = 3)
        cache.put(1, "one")
        cache.put(2, "two")
        cache.put(3, "three")

        assertEquals("one", cache.get(1))
        cache.put(4, "four")

        assertNull(cache.get(2))
        assertEquals("one", cache.get(1))
        assertEquals("three", cache.get(3))
        assertEquals("four", cache.get(4))
        assertEquals(3, cache.size())
    }

    @Test
    fun `concurrent IO writes UI reads and clears remain bounded and safe`() {
        val cache = ThumbnailTileCache<Int, Int>(maxEntries = 3)
        val start = CountDownLatch(1)
        val failures = ConcurrentLinkedQueue<Throwable>()
        val workers = (0 until 6).map { worker ->
            Thread {
                try {
                    start.await()
                    repeat(2_000) { iteration ->
                        val key = (worker * 7 + iteration) % 12
                        when ((worker + iteration) % 4) {
                            0 -> cache.put(key, iteration)
                            1 -> cache.get(key)
                            2 -> cache.clear()
                            else -> {
                                cache.put(key, iteration)
                                cache.get(key)
                            }
                        }
                    }
                } catch (error: Throwable) {
                    failures.add(error)
                }
            }.apply { start() }
        }

        start.countDown()
        workers.forEach { it.join() }

        assertTrue(failures.isEmpty(), failures.joinToString { it.toString() })
        assertTrue(cache.size() <= 3)
    }

    @Test
    fun `late tile completion after video switch cannot repopulate a cleared cache`() {
        val cache = ThumbnailTileCache<Int, String>(maxEntries = 3)
        val guard = ThumbnailPlaybackGuard()
        val previousVideo = Any()
        val currentVideo = Any()

        guard.select(previousVideo)
        assertTrue(guard.publishIfCurrent(previousVideo) { cache.put(0, "old tile") })

        guard.select(currentVideo)
        cache.clear()

        assertFalse(guard.publishIfCurrent(previousVideo) { cache.put(0, "late old tile") })
        assertNull(cache.get(0))
        assertTrue(guard.publishIfCurrent(currentVideo) { cache.put(1, "current tile") })
        assertEquals("current tile", cache.get(1))
    }
}
