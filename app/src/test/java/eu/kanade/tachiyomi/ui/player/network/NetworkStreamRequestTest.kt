package eu.kanade.tachiyomi.ui.player.network

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NetworkStreamRequestTest {

    @Test
    fun `supported stream URL schemes require usable authorities or paths`() {
        assertTrue(isValidNetworkStreamUrl("https://media.example/video.m3u8"))
        assertTrue(isValidNetworkStreamUrl("rtsp://192.0.2.1/live"))
        assertTrue(isValidNetworkStreamUrl("ftp://media.example/video.mp4"))
        assertTrue(isValidNetworkStreamUrl("smb://media.example/share/video.mkv"))
        assertTrue(isValidNetworkStreamUrl("magnet:?xt=urn:btih:0123456789"))
        assertTrue(isValidNetworkStreamUrl("file:///storage/emulated/0/video.mp4"))
        assertTrue(isValidNetworkStreamUrl("content://media/external/video/123"))

        assertFalse(isValidNetworkStreamUrl(""))
        assertFalse(isValidNetworkStreamUrl("https:///missing-host"))
        assertFalse(isValidNetworkStreamUrl("ftp://"))
        assertFalse(isValidNetworkStreamUrl("javascript:alert(1)"))
        assertFalse(isValidNetworkStreamUrl("content:missing-authority"))
        assertFalse(isValidNetworkStreamUrl("file:"))
    }

    @Test
    fun `playlist factory preserves order removes duplicates and supplies fallback title`() {
        val request = createNetworkStreamRequest(
            listOf(
                NetworkStreamRequest.NetworkStreamItem("content://media/1", ""),
                NetworkStreamRequest.NetworkStreamItem("content://media/2", "Second"),
                NetworkStreamRequest.NetworkStreamItem("content://media/1", "Duplicate"),
            ),
        )

        assertNotNull(request)
        assertEquals("content://media/1", request?.url)
        assertEquals("content://media/1", request?.title)
        assertEquals(
            listOf("content://media/1", "content://media/2"),
            request?.playlist?.map { it.url },
        )
        assertEquals(0, request?.playlistIndex)
        assertNull(createNetworkStreamRequest(emptyList()))
    }

    @Test
    fun `request validation rejects malformed headers and subtitle URLs`() {
        val badHeader = NetworkStreamRequest(
            url = "https://media.example/video.mp4",
            title = "Video",
            headers = listOf(NetworkStreamRequest.NetworkHeader("Bad Header", "value")),
        )
        val badSubtitle = NetworkStreamRequest(
            url = "https://media.example/video.mp4",
            title = "Video",
            subtitleUrl = "https:///missing-host",
        )

        assertNotNull(badHeader.validationError())
        assertNotNull(badSubtitle.validationError())
        assertNull(
            NetworkStreamRequest(
                url = "https://media.example/video.mp4",
                title = "Video",
                headers = listOf(NetworkStreamRequest.NetworkHeader("Accept", "video/mp4")),
            ).validationError(),
        )
    }
}
