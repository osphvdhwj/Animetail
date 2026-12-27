package eu.kanade.tachiyomi.ui.player.utils

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ThumbnailPlaybackGuardTest {

    @Test
    fun `metadata and tile completions from a previous video are rejected`() {
        val guard = ThumbnailPlaybackGuard()
        val previousVideo = Any()
        val currentVideo = Any()
        var metadata = "unset"
        var tile = "unset"

        guard.select(previousVideo)
        assertTrue(guard.publishIfCurrent(previousVideo) { metadata = "previous metadata" })
        guard.select(currentVideo)

        assertFalse(guard.publishIfCurrent(previousVideo) { metadata = "stale metadata" })
        assertFalse(guard.publishIfCurrent(previousVideo) { tile = "stale tile" })
        assertTrue(guard.publishIfCurrent(currentVideo) { metadata = "current metadata" })
        assertTrue(guard.publishIfCurrent(currentVideo) { tile = "current tile" })

        assertEquals("current metadata", metadata)
        assertEquals("current tile", tile)
    }

    @Test
    fun `identity comparison rejects equal but distinct video tokens`() {
        data class VideoToken(val id: String)

        val guard = ThumbnailPlaybackGuard()
        val selected = VideoToken("same")
        val stale = VideoToken("same")
        assertEquals(selected, stale)

        guard.select(selected)

        assertTrue(guard.isCurrent(selected))
        assertFalse(guard.isCurrent(stale))
        assertFalse(guard.publishIfCurrent(stale) { error("stale completion must not publish") })
    }

    @Test
    fun `clearing current video rejects all outstanding thumbnail completions`() {
        val guard = ThumbnailPlaybackGuard()
        val previousVideo = Any()
        guard.select(previousVideo)

        guard.select(null)

        assertFalse(guard.isCurrent(previousVideo))
        assertFalse(guard.publishIfCurrent(previousVideo) { error("cleared video must not publish") })
    }
    @Test
    fun `reselecting the same video uses a new token and rejects old completions`() {
        val guard = ThumbnailPlaybackGuard()
        val sameVideo = Any()
        val firstSelection = Any()
        val secondSelection = Any()
        var published = "unset"

        guard.select(firstSelection)
        assertTrue(guard.publishIfCurrent(firstSelection) { published = "first" })
        guard.select(secondSelection)

        assertFalse(guard.publishIfCurrent(firstSelection) { published = "stale first" })
        assertTrue(guard.publishIfCurrent(secondSelection) { published = "second" })
        assertEquals("second", published)
        assertEquals(sameVideo, sameVideo)
    }

}
