package aniyomi.core.common.torrent

import aniyomi.core.common.torrent.model.FileStats
import aniyomi.core.common.torrent.model.Torrent
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import xyz.secozzi.torrserver.TorrServer
import java.io.File
import java.net.URLEncoder
import kotlin.text.split

@Inject
@SingleIn(AppScope::class)
class TorrentServerUtils(
    preferences: TorrentPreferences,
    private val api: TorrentServerApi,
) {
    private val animeTrackers = preferences.torrServerTrackers().get()
        .split("\n")
        .joinToString(",\n")

    fun setTrackersList() {
        TorrServer.addTrackers(animeTrackers)
    }

    fun getTorrentPlayLink(torr: Torrent, index: Int, host: String = "127.0.0.1"): String {
        val file = torr.fileStats?.firstOrNull {
            it.id == index
        }
        val name = file?.let { File(it.path).name } ?: torr.title
        return "http://$host:${api.getPort()}/stream/${name.urlEncode()}?link=${torr.hash}&index=$index&play"
    }

    private fun String.urlEncode(): String = URLEncoder.encode(this, "utf8")

    private companion object {
        // TorrServer gives up on a torrent's metadata after about as long.
        const val FILE_LIST_TIMEOUT_MS = 30_000L
        const val FILE_LIST_POLL_MS = 500L
    }
}
