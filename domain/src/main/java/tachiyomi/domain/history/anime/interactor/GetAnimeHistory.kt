package tachiyomi.domain.history.anime.interactor

import dev.zacsweers.metro.Inject
import java.util.Date
import kotlinx.coroutines.flow.Flow
import tachiyomi.domain.history.anime.model.AnimeHistory
import tachiyomi.domain.history.anime.model.AnimeHistoryWithRelations
import tachiyomi.domain.history.anime.repository.AnimeHistoryRepository

@Inject
class GetAnimeHistory(
    private val repository: AnimeHistoryRepository,
) {

    suspend fun await(animeId: Long): List<AnimeHistory> {
        return repository.getHistoryByAnimeId(animeId)
    }

    fun subscribe(query: String): Flow<List<AnimeHistoryWithRelations>> {
        return repository.getAnimeHistory(query)
    }

    fun subscribePaged(query: String, sortMode: Long, limit: Long, offset: Long): Flow<List<AnimeHistoryWithRelations>> =
        repository.getAnimeHistoryPaged(query, sortMode, limit, offset)

    suspend fun awaitPage(query: String, sortMode: Long, limit: Long, offset: Long): List<AnimeHistoryWithRelations> =
        repository.getAnimeHistoryPage(query, sortMode, limit, offset)

    fun subscribeRecentlyDeleted(): Flow<List<AnimeHistoryWithRelations>> = repository.getRecentlyDeletedAnimeHistory()

    suspend fun awaitUsageStatsSince(cutoff: Date) = repository.getAnimeHistoryUsageStatsSince(cutoff)
}
