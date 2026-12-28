package eu.kanade.tachiyomi.ui.more

/** Pure decisions behind the local-video browser quick actions. */
internal object LocalMediaBrowserQuickActionsPolicy {
    private val PLAYABLE_SCHEMES = setOf(
        "http",
        "https",
        "rtsp",
        "rtmp",
        "rtmps",
        "rtp",
        "udp",
        "tcp",
        "ftp",
        "ftps",
        "smb",
        "srt",
        "hls",
    )

    /** Mirrors MPV Extended's play-link validation: supported protocol and a usable URI. */
    fun isPlayableLink(url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() }) return false
        val uri = runCatching { java.net.URI(trimmed) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase() ?: return false
        if (scheme !in PLAYABLE_SCHEMES) return false
        if (uri.isOpaque) return false
        return !uri.host.isNullOrBlank() || !uri.path.isNullOrBlank()
    }

    /** Returns the most recently played URI still visible, otherwise the first visible URI. */
    fun playTarget(recentlyPlayedUris: List<String>, visibleUris: List<String>): String? {
        if (visibleUris.isEmpty()) return null
        val visible = visibleUris.toSet()
        return recentlyPlayedUris.firstOrNull { it in visible } ?: visibleUris.first()
    }
}
