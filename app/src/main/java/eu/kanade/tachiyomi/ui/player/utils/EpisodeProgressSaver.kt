package eu.kanade.tachiyomi.ui.player.utils

import eu.kanade.tachiyomi.data.database.models.anime.Episode
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import tachiyomi.domain.items.episode.model.EpisodeUpdate

/**
 * Serializes episode progress writes so an older snapshot cannot overwrite a newer one.
 */
class EpisodeProgressSaver(private val update: suspend (EpisodeUpdate) -> Unit) {

    private val mutex = Mutex()

    suspend fun save(episode: Episode) {
        mutex.withLock {
            update(
                EpisodeUpdate(
                    id = episode.id!!,
                    seen = episode.seen,
                    bookmark = episode.bookmark,
                    fillermark = episode.fillermark,
                    lastSecondSeen = episode.last_second_seen,
                    totalSeconds = episode.total_seconds,
                ),
            )
        }
    }
}
