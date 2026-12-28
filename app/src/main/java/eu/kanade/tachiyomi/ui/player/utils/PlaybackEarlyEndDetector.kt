package eu.kanade.tachiyomi.ui.player.utils

/**
 * Distinguishes a genuine end of playback from a stream that unexpectedly jumps to EOF or stops
 * well before its expected duration.
 *
 * The player drives this detector through [start], [onStartPosition], [onSeekRequested],
 * [onPlaybackRestart], and [onPosition]. [endedEarly] is queried when mpv reports EOF.
 */
class PlaybackEarlyEndDetector(
    private val maxJumpSeconds: Float = 30f,
    private val endMarginSeconds: Float = 60f,
) {

    private var lastPosition: Float? = null
    private var seekRequested = false
    private var jumpedToEnd = false

    @Synchronized
    fun start() {
        lastPosition = null
        seekRequested = false
        jumpedToEnd = false
    }

    /**
     * Records the position supplied to mpv before its first playback events arrive.
     * This protects resumed playback from a late first position event.
     */
    @Synchronized
    fun onStartPosition(position: Float) {
        lastPosition = position
    }

    /** Marks the next position change as an intentional app-requested seek. */
    @Synchronized
    fun onSeekRequested() {
        seekRequested = true
        jumpedToEnd = false
    }

    /** Records the position at which mpv is ready to play after loading or seeking. */
    @Synchronized
    fun onPlaybackRestart(position: Float, duration: Float) {
        if (!isUnaskedJumpToEnd(position, duration)) {
            seekRequested = false
            lastPosition = position
        }
    }

    /**
     * Records an observed playback position.
     *
     * @return false when playback unexpectedly jumped to the final frame and the position must
     * not be counted as watched progress.
     */
    @Synchronized
    fun onPosition(position: Float, duration: Float): Boolean {
        if (isUnaskedJumpToEnd(position, duration)) return false
        if (lastPosition != null) lastPosition = position
        return true
    }

    // Lua may seek directly in mpv. Only a large jump landing at EOF is treated as a broken stream.
    // time-pos is observed in whole seconds, so allow for rounding at the final frame.
    private fun isUnaskedJumpToEnd(position: Float, duration: Float): Boolean {
        if (jumpedToEnd) return true
        val last = lastPosition ?: return false
        if (seekRequested || position - last <= maxJumpSeconds) return false
        jumpedToEnd = duration > 0 && position >= duration - 1f
        return jumpedToEnd
    }

    /** Returns whether mpv reported EOF more than [endMarginSeconds] before the expected end. */
    @Synchronized
    fun endedEarly(duration: Float): Boolean {
        if (jumpedToEnd) return true
        val last = lastPosition ?: return false
        return duration > 0 && duration - last > endMarginSeconds
    }
}
