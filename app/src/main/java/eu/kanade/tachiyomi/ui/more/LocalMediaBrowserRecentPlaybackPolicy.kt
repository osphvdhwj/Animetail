package eu.kanade.tachiyomi.ui.more

/** Mirrors MPV Extended's recently-played title treatment using Animetail's playback history. */
internal object LocalMediaBrowserRecentPlaybackPolicy {
    fun isRecentlyPlayed(videoUri: String, recentlyPlayedUris: Set<String>): Boolean =
        videoUri.isNotBlank() && videoUri in recentlyPlayedUris
}
