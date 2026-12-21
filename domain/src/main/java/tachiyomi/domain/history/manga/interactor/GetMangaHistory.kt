package tachiyomi.domain.history.manga.interactor

import dev.zacsweers.metro.Inject
import java.util.Date
import kotlinx.coroutines.flow.Flow
import tachiyomi.domain.history.manga.model.MangaHistory
import tachiyomi.domain.history.manga.model.MangaHistoryWithRelations
import tachiyomi.domain.history.manga.repository.MangaHistoryRepository

@Inject
class GetMangaHistory(
    private val repository: MangaHistoryRepository,
) {

    suspend fun await(mangaId: Long): List<MangaHistory> {
        return repository.getHistoryByMangaId(mangaId)
    }

    fun subscribe(query: String): Flow<List<MangaHistoryWithRelations>> {
        return repository.getMangaHistory(query)
    }

    fun subscribePaged(query: String, sortMode: Long, limit: Long, offset: Long): Flow<List<MangaHistoryWithRelations>> =
        repository.getMangaHistoryPaged(query, sortMode, limit, offset)

    suspend fun awaitPage(query: String, sortMode: Long, limit: Long, offset: Long): List<MangaHistoryWithRelations> =
        repository.getMangaHistoryPage(query, sortMode, limit, offset)

    fun subscribeRecentlyDeleted(): Flow<List<MangaHistoryWithRelations>> = repository.getRecentlyDeletedMangaHistory()

    suspend fun awaitUsageStatsSince(cutoff: Date) = repository.getMangaHistoryUsageStatsSince(cutoff)
}
