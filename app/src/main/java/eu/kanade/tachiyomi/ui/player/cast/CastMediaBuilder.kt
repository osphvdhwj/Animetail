package eu.kanade.tachiyomi.ui.player.cast

import android.content.Context
import android.content.Intent
import android.net.Uri
import aniyomi.core.common.torrent.TorrentFileIndex
import com.google.android.gms.cast.MediaInfo
import com.google.android.gms.cast.MediaMetadata
import com.google.android.gms.cast.MediaTrack
import com.google.android.gms.common.images.WebImage
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.data.torrent.service.TorrentServerService
import eu.kanade.tachiyomi.ui.player.PlayerActivity
import eu.kanade.tachiyomi.ui.player.PlayerViewModel
import eu.kanade.tachiyomi.util.LocalHttpServer
import eu.kanade.tachiyomi.util.LocalHttpServerHolder
import eu.kanade.tachiyomi.util.LocalHttpServerService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import logcat.LogPriority
import mihon.app.di.appGraph
import tachiyomi.core.common.util.system.logcat
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URLEncoder

/** What a cast device shows about the episode it plays. */
data class CastEpisodeInfo(
    val episodeId: Long?,
    val source: AnimeSource?,
    val animeTitle: String,
    val episodeName: String,
    val thumbnailUrl: String?,
)

/** Builds the media sent to cast devices, serving downloads and torrents over the LAN. */
class CastMediaBuilder(context: Context) {

    private val context = context.applicationContext
    private val appGraph by lazy { this.context.appGraph }
    private val prefserver get() = appGraph.localHttpServerHolder
    private val port by lazy { prefserver.port().get() }
    private val torrentServerApi get() = appGraph.torrentServerApi
    private val torrentServerUtils get() = appGraph.torrentServerUtils
    private val hlsFormatProbe by lazy { HlsFormatProbe(appGraph.networkHelper.client) }

    suspend fun buildMediaInfo(video: Video, episode: CastEpisodeInfo): MediaInfo = withContext(Dispatchers.IO) {
        var videoUrl = video.videoUrl
        logcat(LogPriority.DEBUG) { "Video URL: $videoUrl" }

        videoUrl = when {
            isTorrentUrl(videoUrl) -> torrentLinkHandler(videoUrl, video.videoTitle)

            videoUrl.startsWith("content://") -> getLocalServerUrl(videoUrl)

            else -> {
                CastVideoUrl.proxied(context, video, episode.source as? AnimeHttpSource) ?: formatUrlForCast(videoUrl)
            }
        }

        val contentType = when {
            videoUrl.contains(".m3u8") -> HLS_CONTENT_TYPE
            videoUrl.contains(".mpd") -> "application/dash+xml"
            else -> "video/mp4"
        }

        MediaInfo.Builder(videoUrl)
            .setContentType(contentType)
            .setStreamType(MediaInfo.STREAM_TYPE_BUFFERED)
            .apply {
                if (contentType == HLS_CONTENT_TYPE) {
                    val formats = hlsFormatProbe.formatsOf(videoUrl)
                    setHlsSegmentFormat(formats.audio)
                    setHlsVideoSegmentFormat(formats.video)
                }
            }
            .addMetadata(episode)
            .addTracks(video)
            // No duration: the local player's may belong to another video (another quality or server, or
            // the previous episode), and a longer one made forward seeks near the end overshoot it.
            .setCustomData(CastProgressSync.episodeData(episode.episodeId, episode.source?.id))
            .build()
    }

    private fun formatUrlForCast(url: String): String {
        val ip = getLocalIpAddress()
        return url
            .replace("://localhost:", "://$ip:")
            .replace("://127.0.0.1:", "://$ip:")
            .replace("://localhost/", "://$ip/")
            .replace("://127.0.0.1/", "://$ip/")
    }

    private fun isTorrentUrl(url: String): Boolean {
        if (url.startsWith("magnet", ignoreCase = true) || url.endsWith(".torrent", ignoreCase = true)) {
            return true
        }
        if (url.startsWith("content://")) {
            val mime = context.contentResolver.getType(Uri.parse(url))
            if (mime == "application/x-bittorrent") return true
        }
        return false
    }

    private suspend fun torrentLinkHandler(videoUrl: String, quality: String): String {
        TorrentServerService.start(context)
        if (!TorrentServerService.wait(context, 20)) {
            throw IllegalStateException("TorrentServer failed to start for casting")
        }
        torrentServerUtils.setTrackersList()

        val castHost = getLocalIpAddress()
        var index = 0

        if (videoUrl.startsWith("content://")) {
            val torrent = context.contentResolver.openInputStream(Uri.parse(videoUrl))?.use { stream ->
                torrentServerApi.uploadTorrent(stream, quality, false)
            } ?: throw IllegalStateException("Unable to open InputStream for content: $videoUrl")
            return torrentServerUtils.getTorrentPlayLink(torrent, 0, host = castHost)
        }

        if (videoUrl.startsWith("magnet") && videoUrl.contains("index=")) {
            index = try {
                videoUrl.substringAfter("index=").substringBefore("&").toInt()
            } catch (e: NumberFormatException) {
                0
            }
        }

        val currentTorrent = torrentServerApi.addTorrent(videoUrl, quality, "", "", false)
        logcat(LogPriority.DEBUG) { "Torrent URL: $videoUrl" }
        return torrentServerUtils.getTorrentPlayLink(currentTorrent, index, host = castHost)
    }

    private fun MediaInfo.Builder.addMetadata(episode: CastEpisodeInfo): MediaInfo.Builder {
        val metadata = MediaMetadata(MediaMetadata.MEDIA_TYPE_MOVIE).apply {
            putString(MediaMetadata.KEY_TITLE, episode.animeTitle)
            putString(MediaMetadata.KEY_SUBTITLE, episode.episodeName)
            episode.thumbnailUrl?.takeIf { it.isNotEmpty() }?.let { url ->
                addImage(WebImage(Uri.parse(url)))
            }
        }
        return setMetadata(metadata)
    }

    private fun MediaInfo.Builder.addTracks(video: Video): MediaInfo.Builder {
        val subtitleTracks = video.subtitleTracks.mapIndexed { trackIndex, sub ->
            val formattedUrl = formatUrlForCast(sub.url)
            logcat(LogPriority.DEBUG) { "Subtitle URL: $formattedUrl" }
            MediaTrack.Builder(trackIndex.toLong(), MediaTrack.TYPE_TEXT)
                .setContentId(formattedUrl)
                .setSubtype(MediaTrack.SUBTYPE_SUBTITLES)
                .setName(sub.lang)
                .build()
        }

        val audioTracks = video.audioTracks.mapIndexed { trackIndex, audio ->
            val formattedUrl = formatUrlForCast(audio.url)
            MediaTrack.Builder((subtitleTracks.size + trackIndex).toLong(), MediaTrack.TYPE_AUDIO)
                .setContentId(formattedUrl)
                .setName(audio.lang)
                .setContentType("application/x-mpegURL")
                .build()
        }

        return setMediaTracks(subtitleTracks + audioTracks)
    }

    private suspend fun getLocalServerUrl(contentUri: String): String {
        LocalHttpServerService.start(context)
        // The service starts its server asynchronously; a device asking for the file before it
        // listens fails the load (status 2100), so the URL is only handed out once it answers.
        if (!awaitLocalServer()) {
            throw IOException("Local HTTP server did not start in time for casting")
        }
        val ip = getLocalIpAddress()
        val encodedUri = URLEncoder.encode(contentUri, "UTF-8")
        return "http://$ip:$port${LocalHttpServer.FILE_PATH}?uri=$encodedUri"
    }

    private suspend fun awaitLocalServer(): Boolean {
        val serverPort = port.toIntOrNull() ?: return false
        return awaitLocalServer(serverPort)
    }

    private fun getLocalIpAddress(): String = requireCastReachableAddress(CastVideoUrl.localIpAddress(context))
}

internal fun requireCastReachableAddress(address: String?): String =
    address?.takeIf { it.isNotBlank() && it != LOOPBACK }
        ?: throw IOException("Phone is not connected to a cast-reachable local network")

/**
 * Waits until the local HTTP server accepts loopback connections.
 *
 * Kept independent of Android services so the readiness contract can be tested with a local socket.
 */
internal suspend fun awaitLocalServer(
    serverPort: Int,
    attempts: Int = LOCAL_SERVER_ATTEMPTS,
    pollMs: Long = LOCAL_SERVER_POLL_MS,
): Boolean {
    if (serverPort !in 1..65535 || attempts <= 0 || pollMs < 0) return false

    repeat(attempts) {
        val listening = try {
            Socket().use {
                it.connect(InetSocketAddress(LOOPBACK, serverPort), pollMs.coerceAtLeast(1L).toInt())
            }
            true
        } catch (_: IOException) {
            false
        }
        if (listening) return true
        if (pollMs > 0) delay(pollMs)
    }
    return false
}

private const val LOOPBACK = "127.0.0.1"
private const val LOCAL_SERVER_ATTEMPTS = 30
private const val LOCAL_SERVER_POLL_MS = 100L

private const val HLS_CONTENT_TYPE = "application/x-mpegURL"
