package eu.kanade.tachiyomi.ui.player.loader

import android.content.Context
import eu.kanade.tachiyomi.ui.player.PlayerViewModel.VideoTrack
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import java.io.File
import java.util.Locale

/**
 * A user-picked track. MPV track IDs and list positions are transient, so only descriptive
 * identifiers are persisted.
 */
@Serializable
data class RememberedTrack(
    val name: String = "",
    val language: String? = null,
    val off: Boolean = false,
) {
    fun findIn(tracks: List<VideoTrack>): VideoTrack? {
        if (off || name.isBlank()) return null
        return tracks.firstOrNull { track ->
            track.name.equals(name, ignoreCase = true) &&
                compatibleLanguage(language, normalizeLanguage(track.language))
        }
    }

    companion object {
        val OFF = RememberedTrack(off = true)

        fun of(track: VideoTrack) = RememberedTrack(
            name = track.name,
            language = normalizeLanguage(track.language),
        )

        private fun compatibleLanguage(remembered: String?, candidate: String?): Boolean =
            remembered == candidate || remembered == null || candidate == null

        private fun normalizeLanguage(value: String?): String? = value
            ?.trim()
            ?.takeIf(String::isNotEmpty)
            ?.let { Locale.forLanguageTag(it).toLanguageTag().lowercase(Locale.ROOT) }
            ?.takeUnless { it == "und" }
    }
}

/** Track choices are shared across episodes from the same source, matching the reference behavior. */
@Serializable
data class RememberedTracks(
    val subtitle: RememberedTrack? = null,
    val audio: RememberedTrack? = null,
)

/** Bounded, atomic persistence for the most recently used source track choices. */
class RememberedTracksStore(
    private val file: File,
    private val maxSources: Int = DEFAULT_MAX_SOURCES,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private var entries: LinkedHashMap<Long, RememberedTracks>? = null

    fun get(sourceId: Long): RememberedTracks = synchronized(this) {
        loadedEntries()[sourceId] ?: RememberedTracks()
    }

    fun update(sourceId: Long, change: (RememberedTracks) -> RememberedTracks) {
        synchronized(this) {
            val values = loadedEntries()
            val current = values[sourceId] ?: RememberedTracks()
            val updated = change(current)
            if (updated == current) return
            values.remove(sourceId)
            values[sourceId] = updated
            while (values.size > maxSources) values.remove(values.keys.first())
            write(values)
        }
    }

    private fun loadedEntries(): LinkedHashMap<Long, RememberedTracks> {
        entries?.let { return it }
        val stored = try {
            if (file.exists()) json.decodeFromString<Map<Long, RememberedTracks>>(file.readText()) else emptyMap()
        } catch (e: Exception) {
            logcat(LogPriority.WARN, e) { "Discarding unreadable remembered tracks" }
            emptyMap()
        }
        return LinkedHashMap(stored).also { entries = it }
    }

    private fun write(values: Map<Long, RememberedTracks>) {
        try {
            file.parentFile?.mkdirs()
            val temporary = File(file.parentFile, "${file.name}.tmp")
            temporary.writeText(json.encodeToString(values))
            if (!temporary.renameTo(file)) {
                file.writeText(temporary.readText())
                temporary.delete()
            }
        } catch (e: Exception) {
            logcat(LogPriority.WARN, e) { "Couldn't save remembered tracks" }
        }
    }

    companion object {
        private const val DEFAULT_MAX_SOURCES = 500

        @Volatile
        private var instance: RememberedTracksStore? = null

        fun shared(context: Context): RememberedTracksStore =
            instance ?: synchronized(this) {
                instance ?: RememberedTracksStore(
                    File(context.applicationContext.filesDir, "remembered_tracks.json"),
                ).also { instance = it }
            }
    }
}
