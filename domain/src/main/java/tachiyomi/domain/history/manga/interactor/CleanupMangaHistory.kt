package tachiyomi.domain.history.manga.interactor

import dev.zacsweers.metro.Inject
import tachiyomi.domain.history.manga.repository.MangaHistoryRepository
import java.util.Date

@Inject
class CleanupMangaHistory(
    private val repository: MangaHistoryRepository,
) {
    suspend fun await(days: Int) {
        if (days !in setOf(30, 60, 90)) return
        val cutoff = Date(System.currentTimeMillis() - days.toLong() * 24 * 60 * 60 * 1000)
        repository.deleteMangaHistoryBefore(cutoff)
    }
}
