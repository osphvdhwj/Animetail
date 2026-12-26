package eu.kanade.tachiyomi.ui.player.cast

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Assertions.assertThrows
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.net.ServerSocket

class CastLocalServerReadinessTest {

    @Test
    fun `local server URLs reject loopback and missing LAN addresses`() {
        assertThrows(IOException::class.java) { requireCastReachableAddress(null) }
        assertThrows(IOException::class.java) { requireCastReachableAddress("127.0.0.1") }
        requireCastReachableAddress("192.168.1.20") shouldBe "192.168.1.20"
    }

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
