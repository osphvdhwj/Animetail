package eu.kanade.tachiyomi.ui.player.loader

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import java.io.File

/** Hoster and video title that last played for an episode. Names are used because indices can change. */
@Serializable
data class LastPlayedVideo(val hosterName: String, val videoTitle: String)

/** Persists the last selected hoster/video for a bounded number of recent episodes. */
class LastPlayedVideoStore(
    private val file: File,
    private val maxEpisodes: Int = DEFAULT_MAX_EPISODES,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private var entries: LinkedHashMap<String, LastPlayedVideo>? = null

    fun get(sourceId: Long, episodeUrl: String): LastPlayedVideo? = synchronized(this) {
        loadedEntries()[key(sourceId, episodeUrl)]
    }

    fun put(sourceId: Long, episodeUrl: String, video: LastPlayedVideo) {
        synchronized(this) {
            val values = loadedEntries()
            val entryKey = key(sourceId, episodeUrl)
            if (values[entryKey] == video) return
            values.remove(entryKey)
            values[entryKey] = video
            while (values.size > maxEpisodes) values.remove(values.keys.first())
            write(values)
        }
    }

    private fun loadedEntries(): LinkedHashMap<String, LastPlayedVideo> {
        entries?.let { return it }
        val stored = try {
            if (file.exists()) {
                json.decodeFromString<Map<String, LastPlayedVideo>>(file.readText())
            } else {
                emptyMap()
            }
        } catch (e: Exception) {
            logcat(LogPriority.WARN, e) { "Discarding unreadable last played videos" }
            emptyMap()
        }
        return LinkedHashMap(stored).also { entries = it }
    }

    private fun write(values: Map<String, LastPlayedVideo>) {
        try {
            file.parentFile?.mkdirs()
            val temporary = File(file.parentFile, "${file.name}.tmp")
            temporary.writeText(json.encodeToString(values))
            if (!temporary.renameTo(file)) {
                file.writeText(temporary.readText())
                temporary.delete()
            }
        } catch (e: Exception) {
            logcat(LogPriority.WARN, e) { "Couldn't save the last played video" }
        }
    }

    private fun key(sourceId: Long, episodeUrl: String) = "$sourceId|$episodeUrl"

    companion object {
        private const val DEFAULT_MAX_EPISODES = 500

        @Volatile
        private var instance: LastPlayedVideoStore? = null

        fun shared(context: Context): LastPlayedVideoStore {
            return instance ?: synchronized(this) {
                instance ?: LastPlayedVideoStore(
                    File(context.applicationContext.filesDir, "last_played_videos.json"),
                ).also { instance = it }
            }
        }
    }
}
