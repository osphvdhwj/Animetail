package eu.kanade.domain.track.anime.interactor

import android.content.Context
import dev.zacsweers.metro.Inject
import eu.kanade.domain.track.anime.model.toDbTrack
import eu.kanade.domain.track.anime.model.toDomainTrack
import eu.kanade.domain.track.anime.service.DelayedAnimeTrackingUpdateJob
import eu.kanade.domain.track.anime.store.DelayedAnimeTrackingStore
import eu.kanade.domain.track.store.withDelayedTrackingRetry
import eu.kanade.tachiyomi.data.track.TrackerManager
import eu.kanade.tachiyomi.util.system.isOnline
import eu.kanade.tachiyomi.rust.RustCoreEngine
import kotlinx.coroutines.async
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitAll
import logcat.LogPriority
import tachiyomi.core.common.util.lang.withNonCancellableContext
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.track.anime.interactor.GetAnimeTracks
import tachiyomi.domain.track.anime.interactor.InsertAnimeTrack

@Inject
class TrackEpisode(
    private val getTracks: GetAnimeTracks,
    private val trackerManager: TrackerManager,
    private val insertTrack: InsertAnimeTrack,
    private val delayedTrackingStore: DelayedAnimeTrackingStore,
) {

    suspend fun await(context: Context, animeId: Long, episodeNumber: Double, setupJobOnFailure: Boolean = true) {
        withNonCancellableContext {
            val tracks = getTracks.await(animeId)
            if (tracks.isEmpty()) return@withNonCancellableContext

            val services = tracks.map { trackerManager.get(it.trackerId) }
            val eligibleIndices = RustCoreEngine.planEligibleTrackerIndices(
                IntArray(services.size) { if (services[it]?.isLoggedIn == true) 1 else 0 },
                DoubleArray(tracks.size) { tracks[it].lastEpisodeSeen }, episodeNumber,
            ).toHashSet()
            tracks.mapIndexedNotNull { index, track ->
                val service = services[index]
                if (index !in eligibleIndices || service == null) return@mapIndexedNotNull null
                async {
                    runCatching {
                        if (context.isOnline()) {
                            withDelayedTrackingRetry(
                                position = episodeNumber,
                                setupJobOnFailure = setupJobOnFailure,
                                enqueue = { delayedTrackingStore.addAnime(track.id, it) },
                                schedule = { DelayedAnimeTrackingUpdateJob.setupTask(context) },
                            ) {
                                val updatedTrack = service.animeService.refresh(track.toDbTrack())
                                    .toDomainTrack(idRequired = true)!!
                                    .copy(lastEpisodeSeen = episodeNumber)
                                service.animeService.update(updatedTrack.toDbTrack(), true)
                                insertTrack.await(updatedTrack)
                                delayedTrackingStore.removeAnimeItem(track.id, episodeNumber)
                            }
                        } else {
                            delayedTrackingStore.addAnime(track.id, episodeNumber)
                            if (setupJobOnFailure) {
                                DelayedAnimeTrackingUpdateJob.setupTask(context)
                            }
                        }
                    }
                }
            }
                .awaitAll()
                .mapNotNull { it.exceptionOrNull() }
                .also { failures -> failures.firstOrNull { it is CancellationException }?.let { throw it } }
                .forEach { logcat(LogPriority.INFO, it) }
        }
    }
}
