package eu.kanade.tachiyomi.data.track.bangumi

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

class BangumiApiFallbackTest {

    @Test
    fun `cancellation does not retry a public request without authentication`() = runBlocking {
        var fallbackCalled = false

        try {
            executeWithOptionalAuthentication(
                authenticated = { throw CancellationException("request cancelled") },
                unauthenticated = {
                    fallbackCalled = true
                    "fallback"
                },
            )
        } catch (_: CancellationException) {
            // Expected: cancellation must propagate to the caller.
        }

        assertFalse(fallbackCalled)
    }

    @Test
    fun `ordinary authenticated request failures still retry without authentication`() = runBlocking {
        val result = executeWithOptionalAuthentication(
            authenticated = { throw java.io.IOException("authentication unavailable") },
            unauthenticated = { "public result" },
        )

        assertEquals("public result", result)
    }
}
