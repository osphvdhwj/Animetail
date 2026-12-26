package tachiyomi.domain.history.anime.repository

import kotlinx.coroutines.flow.Flow
import tachiyomi.domain.history.anime.model.AnimeHistory
import tachiyomi.domain.history.anime.model.AnimeHistoryUpdate
import tachiyomi.domain.history.anime.model.AnimeHistoryWithRelations
import java.util.Date
import tachiyomi.domain.history.model.HistoryUsageStats

interface AnimeHistoryRepository {

    fun getAnimeHistory(query: String): Flow<List<AnimeHistoryWithRelations>>

    fun getAnimeHistoryPaged(query: String, sortMode: Long, limit: Long, offset: Long): Flow<List<AnimeHistoryWithRelations>>

    suspend fun getAnimeHistoryPage(query: String, sortMode: Long, limit: Long, offset: Long): List<AnimeHistoryWithRelations>

    fun getRecentlyDeletedAnimeHistory(): Flow<List<AnimeHistoryWithRelations>>

    suspend fun getLastAnimeHistory(): AnimeHistoryWithRelations?

    suspend fun resetAnimeHistory(historyId: Long)

    suspend fun restoreAnimeHistory(historyId: Long, seenAt: Date)

    suspend fun getHistoryByAnimeId(animeId: Long): List<AnimeHistory>

    suspend fun getHistoryByAnimeIds(animeIds: List<Long>): Map<Long, List<AnimeHistory>>

    suspend fun resetHistoryByAnimeId(animeId: Long)

    suspend fun deleteAllAnimeHistory(): Boolean

    suspend fun getAnimeHistoryUsageStatsSince(cutoff: Date): HistoryUsageStats

    suspend fun deleteAnimeHistoryBefore(cutoff: Date)
    suspend fun purgeDeletedAnimeHistoryBefore(cutoff: Date)

    suspend fun upsertAnimeHistory(historyUpdate: AnimeHistoryUpdate)
}
