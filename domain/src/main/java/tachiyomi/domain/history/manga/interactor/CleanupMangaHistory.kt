package tachiyomi.domain.history.manga.interactor

import dev.zacsweers.metro.Inject
import tachiyomi.domain.history.interactor.historyRetentionCutoff
import tachiyomi.domain.history.manga.repository.MangaHistoryRepository

@Inject
class CleanupMangaHistory(
    private val repository: MangaHistoryRepository,
) {
    suspend fun await(days: Int) {
        val cutoff = historyRetentionCutoff(days, System.currentTimeMillis()) ?: return
        repository.deleteMangaHistoryBefore(cutoff)
        repository.purgeDeletedMangaHistoryBefore(cutoff)
    }
}
