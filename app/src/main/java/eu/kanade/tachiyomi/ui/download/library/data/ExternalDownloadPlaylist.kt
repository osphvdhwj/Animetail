package eu.kanade.tachiyomi.ui.download.library.data

import android.content.ClipData
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import mihon.app.di.appGraph
import java.io.File
import eu.kanade.tachiyomi.ui.player.MX_PLAYER
import eu.kanade.tachiyomi.ui.player.MX_PLAYER_FREE
import eu.kanade.tachiyomi.ui.player.MX_PLAYER_PRO

/** A downloaded media file and the descriptive metadata shown by external playlist players. */
internal data class ExternalDownloadEntry(
    val uri: Uri,
    val title: String,
    val durationSeconds: Long? = null,
    val mimeType: String = "video/*",
    val sizeBytes: Long? = null,
)

/** Builds an external-player intent for downloaded files, preserving existing content URIs. */
internal fun externalDownloadPlaylist(
    context: Context,
    title: String,
    entries: List<ExternalDownloadEntry>,
): Intent {
    require(entries.isNotEmpty()) { "At least one downloaded video is required" }
    val authority = context.packageName + ".provider"
    val player = context.appGraph.playerPreferences.externalPlayerPreference().get()
    val resolved = entries.map { entry ->
        val contentUri = when (entry.uri.scheme) {
            "content" -> entry.uri
            "file" -> FileProvider.getUriForFile(context, authority, File(requireNotNull(entry.uri.path)))
            else -> throw IllegalArgumentException("Unsupported downloaded media URI: " + entry.uri)
        }
        entry.copy(uri = contentUri)
    }
    val uris = resolved.map { it.uri }

    if (resolved.size == 1) {
        val entry = resolved.single()
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(entry.uri, entry.mimeType)
            putExtra(Intent.EXTRA_TITLE, entry.title)
            putExtra("title", entry.title)
            entry.sizeBytes?.let { putExtra("size", it) }
            addReadGrants(title, entry.uri, uris)
            if (player.isNotEmpty()) setPackage(player)
        }
    }

    if (player in mxPlayers) {
        val native = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uris.first(), "video/*")
            component = ComponentName(player, player + ".ActivityScreen")
            putExtra(Intent.EXTRA_TITLE, resolved.first().title)
            putExtra("title", resolved.first().title)
            putExtra("video_list", uris.toTypedArray())
            putExtra("video_list.name", resolved.map { it.title }.toTypedArray())
            putExtra("video_list_is_explicit", true)
            addReadGrants(title, uris.first(), uris)
        }
        if (native.resolveActivity(context.packageManager) != null) return native
    }

    val playlistFile = writePlaylistFile(context, title, resolved)
    val playlistUri = FileProvider.getUriForFile(context, authority, playlistFile)
    return Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(playlistUri, "application/vnd.apple.mpegurl")
        putExtra(Intent.EXTRA_TITLE, title)
        putExtra("title", title)
        addReadGrants(title, playlistUri, uris)
        if (player.isNotEmpty()) {
            setPackage(player)
            if (resolveActivity(context.packageManager) == null) setDataAndType(playlistUri, "audio/x-mpegurl")
            if (resolveActivity(context.packageManager) == null) {
                setPackage(null)
                setDataAndType(playlistUri, "application/vnd.apple.mpegurl")
            }
        }
    }
}

private fun Intent.addReadGrants(title: String, data: Uri, media: List<Uri>) {
    clipData = ClipData.newRawUri(title, data).apply {
        media.distinct().filterNot { it == data }.forEach { addItem(ClipData.Item(it)) }
    }
    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
}

private fun writePlaylistFile(context: Context, title: String, entries: List<ExternalDownloadEntry>): File {
    val folder = File(context.cacheDir, "download_playlists").apply { mkdirs() }
    folder.listFiles()?.forEach(File::delete)
    return File.createTempFile("downloads-", ".m3u8", folder).apply {
        bufferedWriter().use { it.writeDownloadPlaylist(title, entries) }
    }
}

internal fun Appendable.writeDownloadPlaylist(title: String, entries: List<ExternalDownloadEntry>) {
    appendLine("#EXTM3U")
    appendLine("#PLAYLIST:" + title.playlistLine())
    entries.forEach { entry ->
        appendLine("#EXTINF:" + (entry.durationSeconds ?: -1) + "," + entry.title.playlistLine())
        appendLine(entry.uri.toString())
    }
}

internal fun externalDownloadMimeType(fileName: String): String = when (fileName.substringAfterLast('.', "").lowercase()) {
    "mp4" -> "video/mp4"
    "mkv" -> "video/x-matroska"
    "m3u8" -> "application/x-mpegURL"
    else -> "video/*"
}

private fun String.playlistLine(): String = replace('\r', ' ').replace('\n', ' ')

private val mxPlayers = setOf(MX_PLAYER, MX_PLAYER_FREE, MX_PLAYER_PRO)
