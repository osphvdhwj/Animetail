package tachiyomi.domain.history.anime.interactor

import dev.zacsweers.metro.Inject
import tachiyomi.domain.entries.anime.interactor.GetAnime
import tachiyomi.domain.history.anime.repository.AnimeHistoryRepository
import tachiyomi.domain.items.episode.interactor.GetEpisodesByAnimeId
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.domain.items.episode.service.getEpisodeSort
import eu.kanade.tachiyomi.core.common.rust.RustDomainBridge

@Inject
class GetNextEpisodes(
    private val getEpisodesByAnimeId: GetEpisodesByAnimeId,
    private val getAnime: GetAnime,
    private val historyRepository: AnimeHistoryRepository,
) {

    suspend fun await(onlyUnseen: Boolean = true): List<Episode> {
        val history = historyRepository.getLastAnimeHistory() ?: return emptyList()
        return await(history.animeId, history.episodeId, onlyUnseen)
    }

    suspend fun await(animeId: Long, onlyUnseen: Boolean = true): List<Episode> {
        val anime = getAnime.await(animeId) ?: return emptyList()
        val episodes = getEpisodesByAnimeId.await(animeId)
            .sortedWith(getEpisodeSort(anime, sortDescending = false))

        return if (onlyUnseen) {
            episodes.filterNot { it.seen }
        } else {
            episodes
        }
    }

    suspend fun await(animeId: Long, fromEpisodeId: Long, onlyUnseen: Boolean = true): List<Episode> {
        val episodes = await(animeId, onlyUnseen)
        val currEpisodeIndex = episodes.indexOfFirst { it.id == fromEpisodeId }
        val fromEpisode = episodes.getOrNull(currEpisodeIndex)
        val startIndex = RustDomainBridge.nextItemsStartIndex(
            currentIndex = currEpisodeIndex,
            currentComplete = fromEpisode?.seen ?: false,
            onlyUnread = onlyUnseen,
            itemCount = episodes.size,
        )
        return episodes.subList(startIndex, episodes.size)
    }
}
