package eu.kanade.tachiyomi.data.download

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SynchronizedDownloadIndexTest {

    @Test
    fun `concurrent readers and mutations never iterate a changing map`() = runBlocking {
        val index = SynchronizedDownloadIndex<MutableMap<Int, Int>>()
        index.getOrCreate { mutableMapOf() }

        val readers = (0 until 8).map {
            async(Dispatchers.Default) {
                repeat(1_000) {
                    index.read { values ->
                        values.entries.sumOf { (key, value) ->
                            Thread.yield()
                            key + value
                        }
                    }
                }
            }
        }
        val writers = (0 until 4).map { writer ->
            async(Dispatchers.Default) {
                repeat(1_000) { iteration ->
                    index.mutate { values ->
                        values[writer] = iteration
                    }
                }
            }
        }

        withTimeout(10_000) { (readers + writers).awaitAll() }
        assertEquals(999, index.read { it[0] })
        assertEquals(4, index.read { it.size })
    }

    @Test
    fun `replacement is visible atomically to later readers`() {
        val index = SynchronizedDownloadIndex<Map<Int, String>>()
        index.replace(mapOf(1 to "old"))

        index.replace(mapOf(2 to "new"))

        assertTrue(index.read { it.keys == setOf(2) })
        assertEquals("new", index.read { it[2] })
    }
}
