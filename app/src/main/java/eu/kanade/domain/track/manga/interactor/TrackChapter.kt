package eu.kanade.domain.track.manga.interactor

import android.content.Context
import dev.zacsweers.metro.Inject
import eu.kanade.domain.track.manga.model.toDbTrack
import eu.kanade.domain.track.manga.model.toDomainTrack
import eu.kanade.domain.track.manga.service.DelayedMangaTrackingUpdateJob
import eu.kanade.domain.track.manga.store.DelayedMangaTrackingStore
import eu.kanade.tachiyomi.data.track.TrackerManager
import eu.kanade.tachiyomi.rust.RustCoreEngine
import kotlinx.coroutines.async
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.awaitAll
import logcat.LogPriority
import tachiyomi.core.common.util.lang.withNonCancellableContext
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.track.manga.interactor.GetMangaTracks
import tachiyomi.domain.track.manga.interactor.InsertMangaTrack

@Inject
class TrackChapter(
    private val getTracks: GetMangaTracks,
    private val trackerManager: TrackerManager,
    private val insertTrack: InsertMangaTrack,
    private val delayedTrackingStore: DelayedMangaTrackingStore,
) {

    suspend fun await(context: Context, mangaId: Long, chapterNumber: Double, setupJobOnFailure: Boolean = true) {
        withNonCancellableContext {
            val tracks = getTracks.await(mangaId)
            if (tracks.isEmpty()) return@withNonCancellableContext

            val services = tracks.map { trackerManager.get(it.trackerId) }
            val eligibleIndices = RustCoreEngine.planEligibleTrackerIndices(
                IntArray(services.size) { if (services[it]?.isLoggedIn == true) 1 else 0 },
                DoubleArray(tracks.size) { tracks[it].lastChapterRead }, chapterNumber,
            ).toHashSet()
            tracks.mapIndexedNotNull { index, track ->
                val service = services[index]
                if (index !in eligibleIndices || service == null) return@mapIndexedNotNull null
                async {
                    runCatching {
                        try {
                            val updatedTrack = service.mangaService.refresh(track.toDbTrack())
                                .toDomainTrack(idRequired = true)!!
                                .copy(lastChapterRead = chapterNumber)
                            service.mangaService.update(updatedTrack.toDbTrack(), true)
                            insertTrack.await(updatedTrack)
                            delayedTrackingStore.removeMangaItem(track.id, chapterNumber)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            delayedTrackingStore.addManga(track.id, chapterNumber)
                            if (setupJobOnFailure) {
                                DelayedMangaTrackingUpdateJob.setupTask(context)
                            }
                            throw e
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
