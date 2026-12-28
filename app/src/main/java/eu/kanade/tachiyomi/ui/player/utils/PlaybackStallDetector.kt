package eu.kanade.tachiyomi.ui.player.utils

/**
 * Detects a video that never starts playing: it was handed to mpv, but no playback progress
 * arrived before [timeoutSeconds] seconds elapsed while the user was not pausing playback.
 *
 * The player drives this detector through [start], mpv restart/position/loading events,
 * [suspend] and [resume] while backgrounded, and [tick] once per second.
 */
class PlaybackStallDetector(private val timeoutSeconds: Int) {

    private var active = false
    private var stalledSeconds = 0
    private var loadingSeconds = 0
    private var restartPosition: Float? = null
    private var suspended = false

    /** Whether the current video is still being watched; false once it played, stalled or stopped. */
    val isActive: Boolean
        @Synchronized get() = active

    /** A new video was handed to mpv. */
    @Synchronized
    fun start() {
        active = true
        stalledSeconds = 0
        loadingSeconds = 0
        restartPosition = null
    }

    @Synchronized
    fun stop() {
        active = false
    }

    /** Background time, when mpv events are dropped, does not count toward the timeout. */
    @Synchronized
    fun suspend() {
        suspended = true
    }

    /** Returning to the foreground gives the video a full timeout again. */
    @Synchronized
    fun resume() {
        suspended = false
        stalledSeconds = 0
    }

    /** Records the position from which mpv is ready to play after loading or seeking. */
    @Synchronized
    fun onPlaybackRestart(position: Float) {
        if (active) restartPosition = position
    }

    /**
     * Allows a slow stream to keep opening playlists/segments. Loading progress can reset the
     * timeout only before playback is ready, and only up to [MAX_LOADING_TIMEOUTS] timeouts.
     */
    @Synchronized
    fun onLoadingProgress() {
        if (active && restartPosition == null && loadingSeconds < timeoutSeconds * MAX_LOADING_TIMEOUTS) {
            stalledSeconds = 0
        }
    }

    /** Marks the stream as started once playback advances by at least one second. */
    @Synchronized
    fun onPosition(position: Float) {
        val from = restartPosition ?: return
        if (position >= from + PROGRESS_SECONDS) active = false
    }

    /**
     * Counts one second unless the user paused playback or the player is backgrounded.
     *
     * @return true once, when the video is considered stalled.
     */
    @Synchronized
    fun tick(pausedByUser: Boolean): Boolean {
        if (!active || suspended || pausedByUser) return false
        if (restartPosition == null) loadingSeconds++
        stalledSeconds++
        if (stalledSeconds < timeoutSeconds) return false
        active = false
        return true
    }

    private companion object {
        const val PROGRESS_SECONDS = 1f
        const val MAX_LOADING_TIMEOUTS = 4
    }
}
