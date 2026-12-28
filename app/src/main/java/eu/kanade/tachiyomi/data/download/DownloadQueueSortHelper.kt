package eu.kanade.tachiyomi.data.download

import eu.kanade.tachiyomi.data.download.anime.model.AnimeDownload
import eu.kanade.tachiyomi.data.download.manga.model.MangaDownload
import tachiyomi.domain.download.service.DownloadQueueSort

/**
 * Pure sorting operations shared by the Anime and Manga download queues.
 *
 * Sorting is applied within each source group. Kotlin's sorted operations are stable,
 * preserving the original queue order when comparator keys are equal.
 */
object DownloadQueueSortHelper {

    @JvmName("applyAnimeSort")
    fun applySort(mode: DownloadQueueSort, list: List<AnimeDownload>): List<AnimeDownload> =
        when (mode) {
            DownloadQueueSort.ADDED_TIME -> addedTime(list)
            DownloadQueueSort.TITLE -> byTitle(list) { it.anime.title }
            DownloadQueueSort.SIZE -> bySize(list) { it.totalBytes }
            DownloadQueueSort.PROGRESS -> byProgress(list) { it.progress }
        }

    @JvmName("applyMangaSort")
    fun applySort(mode: DownloadQueueSort, list: List<MangaDownload>): List<MangaDownload> =
        when (mode) {
            DownloadQueueSort.ADDED_TIME -> addedTime(list)
            DownloadQueueSort.TITLE -> byTitle(list) { it.manga.title }
            DownloadQueueSort.SIZE -> bySize(list) { it.pages?.size ?: 0 }
            DownloadQueueSort.PROGRESS -> byProgress(list) { it.progress }
        }

    private fun <T> addedTime(list: List<T>): List<T> = list

    private fun <T> byTitle(list: List<T>, title: (T) -> String): List<T> =
        list.sortedBy { title(it).lowercase() }

    private fun <T, R : Comparable<R>> bySize(list: List<T>, size: (T) -> R): List<T> =
        list.sortedByDescending(size)

    private fun <T, R : Comparable<R>> byProgress(list: List<T>, progress: (T) -> R): List<T> =
        list.sortedByDescending(progress)
}
