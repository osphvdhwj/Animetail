package eu.kanade.tachiyomi.ui.player.utils

/**
 * Rejects mpv events that were queued for a video which is no longer current.
 *
 * PlayerObserver captures the playback id on mpv's callback thread before dispatching
 * the event to the activity's main thread.
 */
internal fun isCurrentPlaybackEvent(eventPlaybackId: Int, currentPlaybackId: Int): Boolean =
    eventPlaybackId == currentPlaybackId

internal fun hasPlaybackStartedForPlayback(startedPlaybackId: Int?, currentPlaybackId: Int): Boolean =
    startedPlaybackId == currentPlaybackId

