package tachiyomi.domain.history.manga.repository

import kotlinx.coroutines.flow.Flow
import tachiyomi.domain.history.manga.model.MangaHistory
import tachiyomi.domain.history.manga.model.MangaHistoryUpdate
import tachiyomi.domain.history.manga.model.MangaHistoryWithRelations
import java.util.Date
import tachiyomi.domain.history.model.HistoryUsageStats

interface MangaHistoryRepository {

    fun getMangaHistory(query: String): Flow<List<MangaHistoryWithRelations>>

    fun getMangaHistoryPaged(query: String, sortMode: Long, limit: Long, offset: Long): Flow<List<MangaHistoryWithRelations>>

    suspend fun getMangaHistoryPage(query: String, sortMode: Long, limit: Long, offset: Long): List<MangaHistoryWithRelations>

    fun getRecentlyDeletedMangaHistory(): Flow<List<MangaHistoryWithRelations>>

    suspend fun getLastMangaHistory(): MangaHistoryWithRelations?

    suspend fun getTotalReadDuration(): Long

    suspend fun getHistoryByMangaId(mangaId: Long): List<MangaHistory>

    suspend fun getHistoryByMangaIds(mangaIds: List<Long>): Map<Long, List<MangaHistory>>

    suspend fun resetMangaHistory(historyId: Long)

    suspend fun restoreMangaHistory(historyId: Long, readAt: Date)

    suspend fun resetHistoryByMangaId(mangaId: Long)

    suspend fun deleteAllMangaHistory(): Boolean

    suspend fun getMangaHistoryUsageStatsSince(cutoff: Date): HistoryUsageStats

    suspend fun deleteMangaHistoryBefore(cutoff: Date)
    suspend fun purgeDeletedMangaHistoryBefore(cutoff: Date)

    suspend fun upsertMangaHistory(historyUpdate: MangaHistoryUpdate)
}
