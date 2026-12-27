package eu.kanade.tachiyomi.ui.more

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test

class NetworkStreamHeaderTest {

    @Test
    fun `valid headers are parsed and preserved`() {
        val result = parseHeaderLines("Accept: video/mp4\nX-Playback-Mode: direct")

        result.isSuccess shouldBe true
        result.getOrThrow().map { it.name to it.value } shouldBe listOf(
            "Accept" to "video/mp4",
            "X-Playback-Mode" to "direct",
        )
    }

    @Test
    fun `invalid header names are rejected with their source line`() {
        val result = parseHeaderLines("Accept: video/mp4\nBad Header: value")

        result.isFailure shouldBe true
        (result.exceptionOrNull() as HeaderFormatException).lineIndex shouldBe 1
    }

    @Test
    fun `header values containing line breaks are rejected`() {
        val result = parseHeaderLines("X-Test: first\rsecond")

        result.isFailure shouldBe true
    }
}
