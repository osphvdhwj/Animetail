package eu.kanade.tachiyomi.data.coil

import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

class AnimeImageFetcherSourceTest {

    @Test
    fun `source lookup waits for extension manager initialization`() = runBlocking {
        val initialized = MutableStateFlow(false)
        var lookedUp = false

        val lookup = async {
            awaitAnimeSourceInitialization(initialized) {
                lookedUp = true
                "source"
            }
        }

        yield()
        assertFalse(lookedUp)

        initialized.value = true
        assertEquals("source", lookup.await())
        assertEquals(true, lookedUp)
    }
}
