package eu.kanade.tachiyomi.ui.player.network

import eu.kanade.tachiyomi.animesource.model.Track
import eu.kanade.tachiyomi.animesource.model.Video
import kotlinx.serialization.Serializable
import okhttp3.Headers

private val uriUserInfoPattern = Regex("""(?i)(\b[a-z][a-z0-9+.-]*://)([^/\s?#@]+)@""")
private val sensitiveHeaderPattern = Regex(
    """(?i)\b([^:\r\n]*(?:authorization|proxy-authorization|cookie|token|secret|api[-_]?key|password|auth)[^:\r\n]*)\s*:\s*[^\r\n]*""",
)

/** Removes URI user-info and secret HTTP headers before diagnostics reach logs or UI errors. */
internal fun redactUriUserInfo(value: String): String {
    val redactedUris = uriUserInfoPattern.replace(value) { match -> "${match.groupValues[1]}[redacted]@" }
    return sensitiveHeaderPattern.replace(redactedUris) { match -> "${match.groupValues[1]}: [redacted]" }
}

@Serializable
data class NetworkStreamRequest(
    val url: String,
    val title: String,
    val subtitleUrl: String? = null,
    val subtitleLabel: String? = null,
    val headers: List<NetworkHeader> = emptyList(),
    val playlist: List<NetworkStreamItem> = emptyList(),
    val playlistIndex: Int = 0,
) {

    @Serializable
    data class NetworkHeader(val name: String, val value: String) {
        override fun toString(): String = "$name=[redacted]"
    }

    @Serializable
    data class NetworkStreamItem(val url: String, val title: String) {
        override fun toString(): String = "NetworkStreamItem(url=${redactUriUserInfo(url)}, title=$title)"
    }

    override fun toString(): String {
        val safePlaylistTitles = playlist.joinToString { it.title }
        return "NetworkStreamRequest(url=${redactUriUserInfo(url)}, title=$title, " +
            "subtitleUrl=${subtitleUrl?.let(::redactUriUserInfo)}, subtitleLabel=$subtitleLabel, " +
            "headers=$headers, playlistTitles=[$safePlaylistTitles], playlistIndex=$playlistIndex)"
    }

    fun toHeaders(): Headers? {
        if (headers.isEmpty()) return null

        val builder = Headers.Builder()
        headers.forEach { header ->
            builder.add(header.name, header.value)
        }
        return builder.build()
    }

    fun toVideo(): Video {
        val subtitleTracks = subtitleUrl
            ?.let {
                listOf(
                    Track(
                        url = it,
                        lang = subtitleLabel?.takeIf { label -> label.isNotBlank() } ?: "",
                    ),
                )
            }
            ?: emptyList()

        return Video(
            videoUrl = url,
            videoTitle = title.ifBlank { url },
            headers = toHeaders(),
            preferred = true,
            subtitleTracks = subtitleTracks,
            initialized = true,
        )
    }

    companion object {
        const val EXTRA_KEY = "networkStreamRequest"
    }
}
