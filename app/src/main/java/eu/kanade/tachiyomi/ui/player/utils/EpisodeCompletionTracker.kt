package eu.kanade.tachiyomi.ui.player.utils

/**
 * Allows a loaded episode to cross the watched threshold only once.
 *
 * Player position updates continue after the threshold; repeatedly completing the same episode
 * would otherwise refresh trackers on every tick and can trigger remote rate limits.
 */
internal class EpisodeCompletionTracker {

    private var completedEpisodeId: Long? = null

    /**
     * Loading the episode that was just completed (for example after a quality/server change)
     * keeps it completed. Loading another episode permits a future completion.
     */
    fun onEpisodeLoaded(episodeId: Long?) {
        if (episodeId != completedEpisodeId) completedEpisodeId = null
    }

    /** Returns true only for the first completion until another episode is loaded. */
    fun complete(episodeId: Long?): Boolean {
        if (episodeId == completedEpisodeId) return false
        completedEpisodeId = episodeId
        return true
    }
}
