package eu.kanade.tachiyomi.ui.player.utils

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackEventGuardTest {

    @Test
    fun currentPlaybackEventIsAccepted() {
        assertTrue(isCurrentPlaybackEvent(eventPlaybackId = 8, currentPlaybackId = 8))
    }

    @Test
    fun stalePlaybackEventIsRejected() {
        assertFalse(isCurrentPlaybackEvent(eventPlaybackId = 7, currentPlaybackId = 8))
    }

    @Test
    fun historyIsSavedOnlyForPlaybackThatRestarted() {
        assertTrue(hasPlaybackStartedForPlayback(startedPlaybackId = 8, currentPlaybackId = 8))
        assertFalse(hasPlaybackStartedForPlayback(startedPlaybackId = null, currentPlaybackId = 8))
        assertFalse(hasPlaybackStartedForPlayback(startedPlaybackId = 7, currentPlaybackId = 8))
    }
}
