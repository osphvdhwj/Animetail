package eu.kanade.tachiyomi.data.discover.cache

import kotlinx.coroutines.CancellationException
import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class DiscoverCacheCancellationTest {

    @Test
    fun `cache fallback rethrows the original cancellation exception`() {
        val cancellation = CancellationException("cancel cache operation")

        val thrown = assertThrows(CancellationException::class.java) {
            cancellation.rethrowCacheCancellation()
        }

        assertSame(cancellation, thrown)
    }

    @Test
    fun `cache fallback leaves ordinary failures recoverable`() {
        assertDoesNotThrow {
            IllegalStateException("cache unavailable").rethrowCacheCancellation()
        }
    }
}
