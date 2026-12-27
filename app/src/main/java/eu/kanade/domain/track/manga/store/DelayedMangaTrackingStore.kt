package eu.kanade.domain.track.manga.store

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
class DelayedMangaTrackingStore(context: Context) {

    /**
     * Preference file where queued tracking updates are stored.
     */
    private val preferences = context.getSharedPreferences("tracking_queue_manga", Context.MODE_PRIVATE)

    fun addManga(trackId: Long, lastChapterRead: Double) {
        val position = parseDelayedTrackingPosition(lastChapterRead) ?: return
        synchronized(preferences) {
            val previousLastChapterRead = parseDelayedTrackingPosition(preferences.all[trackId.toString()]) ?: 0f
            if (position > previousLastChapterRead) {
                logcat(LogPriority.DEBUG) { "Queuing track item: $trackId, last chapter read: $position" }
                preferences.edit {
                    putFloat(trackId.toString(), position)
                }
            }
        }
    }

    fun removeMangaItem(trackId: Long, syncedPosition: Double? = null) {
        synchronized(preferences) {
            val key = trackId.toString()
            if (syncedPosition != null) {
                val expected = parseDelayedTrackingPosition(syncedPosition) ?: return@synchronized
                val current = parseDelayedTrackingPosition(preferences.all[key]) ?: return@synchronized
                if (current > expected) return@synchronized
            }
            preferences.edit {
                remove(key)
            }
        }
    }

    /** Commits legacy queue data before its shared-file entry is deleted. */
    internal fun importLegacyItem(trackId: Long, position: Float): Boolean = synchronized(preferences) {
        val key = trackId.toString()
        val previous = parseDelayedTrackingPosition(preferences.all[key]) ?: 0f
        if (position <= previous) return@synchronized true
        preferences.edit().putFloat(key, position).commit()
    }

    fun getMangaItems(): List<DelayedTrackingItem> {
        return parseDelayedTrackingQueueEntries(preferences.all).map {
            DelayedTrackingItem(
                trackId = it.trackId,
                lastChapterRead = it.position,
            )
        }
    }

    data class DelayedTrackingItem(
        val trackId: Long,
        val lastChapterRead: Float,
    )
}
