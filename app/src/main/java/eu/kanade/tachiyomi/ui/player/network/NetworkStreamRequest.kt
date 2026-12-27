package eu.kanade.tachiyomi.ui.player.network

import eu.kanade.tachiyomi.animesource.model.Track
import java.net.URLDecoder
import eu.kanade.tachiyomi.animesource.model.Video
import kotlinx.serialization.Serializable
import okhttp3.Headers

private val uriUserInfoPattern = Regex("""(?i)(\b[a-z][a-z0-9+.-]*://)([^/\s?#@]+)@""")
private val queryParameterPattern = Regex("""([?&;#])([^=&#;\s]+)=([^&#;\s]*)""")
private val sensitiveQueryParameterNames = setOf(
    "access_token", "refresh_token", "id_token", "token", "api_key", "apikey", "key", "secret",
    "client_secret", "password", "passwd", "auth", "authorization", "signature", "sig",
    "credential", "credentials", "session", "sessionid", "session_id", "sid", "jwt", "hmac", "ticket", "authkey", "oauth_code", "awsaccesskeyid", "googleaccessid", "policy",
)
private val sensitiveHeaderPattern = Regex(
    """(?i)\b([^:\r\n]*(?:authorization|proxy-authorization|cookie|token|secret|api[-_]?key|password|auth)[^:\r\n]*)\s*:\s*[^\r\n]*""",
)

/** Removes URI user-info and secret HTTP headers before diagnostics reach logs or UI errors. */
internal fun redactUriUserInfo(value: String): String {
    val redactedUris = uriUserInfoPattern.replace(value) { match -> "${match.groupValues[1]}[redacted]@" }
    val redactedQuery = queryParameterPattern.replace(redactedUris) { match ->
        val encodedName = match.groupValues[2]
        val decodedName = runCatching { URLDecoder.decode(encodedName, Charsets.UTF_8.name()) }
            .getOrDefault(encodedName)
            .lowercase()
            .replace('-', '_')
        val sensitive = decodedName in sensitiveQueryParameterNames ||
            sensitiveQueryParameterNames.any { name ->
                decodedName.startsWith("${name}_") || decodedName.endsWith("_$name")
            }
        if (sensitive) "${match.groupValues[1]}$encodedName=[redacted]" else match.value
    }
    return sensitiveHeaderPattern.replace(redactedQuery) { match -> "${match.groupValues[1]}: [redacted]" }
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
