package eu.kanade.domain.track.store

import android.content.Context
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.domain.track.anime.store.DelayedAnimeTrackingStore
import eu.kanade.domain.track.manga.store.DelayedMangaTrackingStore
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import tachiyomi.domain.track.anime.interactor.GetAnimeTracks
import tachiyomi.domain.track.manga.interactor.GetMangaTracks

/**
 * Moves the pre-split queue into media-specific preference files without guessing ownership.
 *
 * The old queue shared numeric IDs between Anime and Manga. An entry is migrated only when
 * exactly one database contains that ID. Ambiguous and orphaned rows stay in the legacy file
 * so neither media type can consume or delete another type's progress.
 */
@Inject
@SingleIn(AppScope::class)
class DelayedTrackingQueueMigration(
    context: Context,
    private val getAnimeTracks: GetAnimeTracks,
    private val getMangaTracks: GetMangaTracks,
    private val animeStore: DelayedAnimeTrackingStore,
    private val mangaStore: DelayedMangaTrackingStore,
) {
    private val legacyPreferences = context.getSharedPreferences("tracking_queue", Context.MODE_PRIVATE)
    private val mutex = Mutex()

    suspend fun migrate() = mutex.withLock {
        val entries = parseLegacyDelayedTrackingQueueEntries(legacyPreferences.all)
        if (entries.isEmpty()) return@withLock

        val animeIds = getAnimeTracks.await().mapTo(HashSet()) { it.id }
        val mangaIds = getMangaTracks.await().mapTo(HashSet()) { it.id }

        entries.forEach { entry ->
            val belongsToAnime = entry.trackId in animeIds
            val belongsToManga = entry.trackId in mangaIds
            val imported = when {
                belongsToAnime && !belongsToManga ->
                    animeStore.importLegacyItem(entry.trackId, entry.position)
                belongsToManga && !belongsToAnime ->
                    mangaStore.importLegacyItem(entry.trackId, entry.position)
                else -> false
            }

            // Preserve unresolved rows. Remove a source row only after the destination commit
            // succeeds, making process death during migration safe and retryable.
            if (imported) {
                legacyPreferences.edit().remove(entry.sourceKey).commit()
            }
        }
    }
}
