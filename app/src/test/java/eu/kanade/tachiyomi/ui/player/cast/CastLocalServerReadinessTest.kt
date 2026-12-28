package eu.kanade.tachiyomi.ui.player.cast

import io.kotest.matchers.shouldBe
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.net.ServerSocket

class CastLocalServerReadinessTest {

    @Test
    fun `readiness succeeds when the local server is listening`() = runTest {
        ServerSocket(0).use { server ->
            awaitLocalServer(server.localPort, attempts = 1, pollMs = 100L) shouldBe true
        }
    }

    @Test
    fun `readiness fails when the local server is not listening`() = runTest {
        val port = ServerSocket(0).use { it.localPort }

        awaitLocalServer(port, attempts = 1, pollMs = 100L) shouldBe false
    }
}
