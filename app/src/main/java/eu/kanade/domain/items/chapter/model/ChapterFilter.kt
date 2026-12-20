package eu.kanade.domain.items.chapter.model

import eu.kanade.domain.entries.manga.model.downloadedFilter
import eu.kanade.tachiyomi.data.download.manga.MangaDownloadManager
import eu.kanade.tachiyomi.ui.entries.manga.ChapterList
import tachiyomi.domain.entries.applyFilter
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.domain.items.chapter.model.Chapter
import tachiyomi.domain.items.chapter.service.getChapterSort
import tachiyomi.source.local.entries.manga.isLocal

/**
 * Applies the view filters to the list of chapters obtained from the database.
 * @return an observable of the list of chapters filtered and sorted.
 */
private fun triMode(state: tachiyomi.core.common.preference.TriState): Int = when (state) {
    tachiyomi.core.common.preference.TriState.DISABLED -> 0
    tachiyomi.core.common.preference.TriState.ENABLED_IS -> 1
    tachiyomi.core.common.preference.TriState.ENABLED_NOT -> 2
}

private fun mangaSortCode(manga: Manga): Int = when (manga.sorting) {
    Manga.CHAPTER_SORTING_SOURCE -> 0
    Manga.CHAPTER_SORTING_NUMBER -> 1
    Manga.CHAPTER_SORTING_UPLOAD_DATE -> 2
    Manga.CHAPTER_SORTING_ALPHABET -> 3
    else -> throw NotImplementedError("Invalid chapter sorting method: ${manga.sorting}")
}

fun List<Chapter>.applyFilters(manga: Manga, downloadManager: MangaDownloadManager, downloadedOnly: Boolean = false): List<Chapter> {
    if (isEmpty()) return emptyList()
    val isLocalManga = manga.isLocal()
    val needDl = manga.downloadedFilter(downloadedOnly) != tachiyomi.core.common.preference.TriState.DISABLED
    val sortType = mangaSortCode(manga)
    val filterModes = intArrayOf(
        triMode(manga.unreadFilter),
        triMode(manga.bookmarkedFilter),
        0,
        triMode(manga.downloadedFilter(downloadedOnly)),
    )
    val n = size
    val flags = IntArray(n) { i ->
        val ch = get(i)
        var m = 0
        if (!ch.read) m = m or 1
        if (ch.bookmark) m = m or 2
        val dl = isLocalManga || (needDl && downloadManager.isChapterDownloaded(ch.name, ch.scanlator, ch.url, manga.title, manga.source))
        if (dl) m = m or 8
        m
    }
    val emptyLong = LongArray(0)
    val sourceOrders = if (sortType == 0) LongArray(n) { get(it).sourceOrder } else emptyLong
    val numbers = if (sortType == 1) DoubleArray(n) { get(it).chapterNumber } else DoubleArray(0)
    val dates = if (sortType == 2) LongArray(n) { val c = get(it); c.dateUploadOverride.takeIf { d -> d > 0 } ?: c.dateUpload } else emptyLong
    val names = if (sortType == 3) List(n) { get(it).name } else emptyList()

    val indices = eu.kanade.tachiyomi.rust.RustCoreEngine.filterAndSortMediaItems(
        flagsBitmask = flags,
        filterModes = filterModes,
        sortType = sortType,
        sortDescending = manga.sortDescending(),
        sourceOrders = sourceOrders,
        numbers = numbers,
        uploadDates = dates,
        names = names,
    )
    return indices.map { get(it) }
}

/**
 * Applies the view filters to the list of chapters obtained from the database.
 * @return an observable of the list of chapters filtered and sorted.
 */
fun List<ChapterList.Item>.applyFilters(manga: Manga, downloadedOnly: Boolean = false): Sequence<ChapterList.Item> {
    if (isEmpty()) return emptySequence()
    val isLocalManga = manga.isLocal()
    val sortType = mangaSortCode(manga)
    val filterModes = intArrayOf(
        triMode(manga.unreadFilter),
        triMode(manga.bookmarkedFilter),
        0,
        triMode(manga.downloadedFilter(downloadedOnly)),
    )
    val n = size
    val flags = IntArray(n) { i ->
        val item = get(i)
        val ch = item.chapter
        var m = 0
        if (!ch.read) m = m or 1
        if (ch.bookmark) m = m or 2
        if (item.isDownloaded || isLocalManga) m = m or 8
        m
    }
    val emptyLong = LongArray(0)
    val sourceOrders = if (sortType == 0) LongArray(n) { get(it).chapter.sourceOrder } else emptyLong
    val numbers = if (sortType == 1) DoubleArray(n) { get(it).chapter.chapterNumber } else DoubleArray(0)
    val dates = if (sortType == 2) LongArray(n) { val c = get(it).chapter; c.dateUploadOverride.takeIf { d -> d > 0 } ?: c.dateUpload } else emptyLong
    val names = if (sortType == 3) List(n) { get(it).chapter.name } else emptyList()

    val indices = eu.kanade.tachiyomi.rust.RustCoreEngine.filterAndSortMediaItems(
        flagsBitmask = flags,
        filterModes = filterModes,
        sortType = sortType,
        sortDescending = manga.sortDescending(),
        sourceOrders = sourceOrders,
        numbers = numbers,
        uploadDates = dates,
        names = names,
    )
    return indices.asSequence().map { get(it) }
}
