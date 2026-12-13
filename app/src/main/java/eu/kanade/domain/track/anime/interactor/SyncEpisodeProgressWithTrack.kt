package eu.kanade.domain.track.anime.interactor

import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CancellationException
import eu.kanade.domain.track.anime.model.toDbTrack
import eu.kanade.tachiyomi.data.track.AnimeTracker
import eu.kanade.tachiyomi.data.track.EnhancedAnimeTracker
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import tachiyomi.domain.items.episode.interactor.GetEpisodesByAnimeId
import tachiyomi.domain.items.episode.interactor.UpdateEpisode
import tachiyomi.domain.items.episode.model.toEpisodeUpdate
import tachiyomi.domain.track.anime.interactor.InsertAnimeTrack
import tachiyomi.domain.track.anime.model.AnimeTrack
import kotlin.math.max

@Inject
class SyncEpisodeProgressWithTrack(
    private val updateEpisode: UpdateEpisode,
    private val insertTrack: InsertAnimeTrack,
    private val getEpisodesByAnimeId: GetEpisodesByAnimeId,
) {

    suspend fun await(
        animeId: Long,
        remoteTrack: AnimeTrack,
        service: AnimeTracker,
    ) {
        if (service !is EnhancedAnimeTracker) {
            return
        }

        val sortedEpisodes = getEpisodesByAnimeId.await(animeId)
            .sortedBy { it.episodeNumber }
            .filter { it.isRecognizedNumber }

        val updateIndices = eu.kanade.tachiyomi.rust.RustCoreEngine.planTrackProgressUpdateIndices(
            entryNumbers = DoubleArray(sortedEpisodes.size) { sortedEpisodes[it].episodeNumber.toDouble() },
            seenFlags = IntArray(sortedEpisodes.size) { if (sortedEpisodes[it].seen) 1 else 0 },
            remoteProgress = remoteTrack.lastEpisodeSeen,
        )
        val episodeUpdates = updateIndices.map { index -> sortedEpisodes[index].copy(seen = true).toEpisodeUpdate() }

        // only take into account continuous watching
        val localLastSeen = eu.kanade.tachiyomi.rust.RustCoreEngine.continuousProgress(
            DoubleArray(sortedEpisodes.size) { sortedEpisodes[it].episodeNumber.toDouble() },
            IntArray(sortedEpisodes.size) { if (sortedEpisodes[it].seen) 1 else 0 },
        ).toFloat()
        val lastSeen = max(remoteTrack.lastEpisodeSeen, localLastSeen.toDouble())
        val updatedTrack = remoteTrack.copy(lastEpisodeSeen = lastSeen)

        try {
            service.update(updatedTrack.toDbTrack())
            updateEpisode.awaitAll(episodeUpdates)
            insertTrack.await(updatedTrack)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            logcat(LogPriority.WARN, e)
        }
    }
}
