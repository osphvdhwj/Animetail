package eu.kanade.domain.track.anime.store

import eu.kanade.domain.track.store.parseDelayedTrackingPosition
import eu.kanade.domain.track.store.parseDelayedTrackingQueueEntries
import android.content.Context
import androidx.core.content.edit
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat

@Inject
@SingleIn(AppScope::class)
class DelayedAnimeTrackingStore(context: Context) {

    /**
     * Preference file where queued tracking updates are stored.
     */
    private val preferences = context.getSharedPreferences("tracking_queue", Context.MODE_PRIVATE)

    fun addAnime(trackId: Long, lastEpisodeSeen: Double) {
        val position = parseDelayedTrackingPosition(lastEpisodeSeen) ?: return
        val previousLastEpisodeSeen = parseDelayedTrackingPosition(preferences.all[trackId.toString()]) ?: 0f
        if (position > previousLastEpisodeSeen) {
            logcat(LogPriority.DEBUG) { "Queuing track item: $trackId, last episode seen: $position" }
            preferences.edit {
                putFloat(trackId.toString(), position)
            }
        }
    }

    fun removeAnimeItem(trackId: Long) {
        preferences.edit {
            remove(trackId.toString())
        }
    }

    fun getAnimeItems(): List<DelayedAnimeTrackingItem> {
        return parseDelayedTrackingQueueEntries(preferences.all).map {
            DelayedAnimeTrackingItem(
                trackId = it.trackId,
                lastEpisodeSeen = it.position,
            )
        }
    }

    data class DelayedAnimeTrackingItem(
        val trackId: Long,
        val lastEpisodeSeen: Float,
    )
}
