package eu.kanade.domain.items.episode.model

import eu.kanade.domain.entries.anime.model.downloadedFilter
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadManager
import eu.kanade.tachiyomi.ui.entries.anime.EpisodeList
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.entries.applyFilter
import tachiyomi.domain.items.episode.model.Episode
import tachiyomi.domain.items.episode.service.getEpisodeSort
import tachiyomi.source.local.entries.anime.isLocal

/**
 * Applies the view filters to the list of episodes obtained from the database.
 * @return an observable of the list of episodes filtered and sorted.
 */
private fun triMode(state: tachiyomi.core.common.preference.TriState): Int = when (state) {
    tachiyomi.core.common.preference.TriState.DISABLED -> 0
    tachiyomi.core.common.preference.TriState.ENABLED_IS -> 1
    tachiyomi.core.common.preference.TriState.ENABLED_NOT -> 2
}

private fun animeSortCode(anime: Anime): Int = when (anime.sorting) {
    Anime.EPISODE_SORTING_SOURCE -> 0
    Anime.EPISODE_SORTING_NUMBER -> 1
    Anime.EPISODE_SORTING_UPLOAD_DATE -> 2
    Anime.EPISODE_SORTING_ALPHABET -> 3
    else -> throw NotImplementedError("Invalid episode sorting method: ${anime.sorting}")
}

fun List<Episode>.applyFilters(anime: Anime, downloadManager: AnimeDownloadManager, downloadedOnly: Boolean = false): List<Episode> {
    if (isEmpty()) return emptyList()
    val isLocalAnime = anime.isLocal()
    val needDl = anime.downloadedFilter(downloadedOnly) != tachiyomi.core.common.preference.TriState.DISABLED
    val sortType = animeSortCode(anime)
    val filterModes = intArrayOf(
        triMode(anime.unseenFilter),
        triMode(anime.bookmarkedFilter),
        triMode(anime.fillermarkedFilter),
        triMode(anime.downloadedFilter(downloadedOnly)),
    )
    val n = size
    val flags = IntArray(n) { i ->
        val ep = get(i)
        var m = 0
        if (!ep.seen) m = m or 1
        if (ep.bookmark) m = m or 2
        if (ep.fillermark) m = m or 4
        val dl = isLocalAnime || (needDl && downloadManager.isEpisodeDownloaded(ep.name, ep.scanlator, ep.url, anime.title, anime.source))
        if (dl) m = m or 8
        m
    }
    val emptyLong = LongArray(0)
    val sourceOrders = if (sortType == 0) LongArray(n) { get(it).sourceOrder } else emptyLong
    val numbers = if (sortType == 1) DoubleArray(n) { get(it).episodeNumber } else DoubleArray(0)
    val dates = if (sortType == 2) LongArray(n) { val e = get(it); e.dateUploadOverride.takeIf { d -> d > 0 } ?: e.dateUpload } else emptyLong
    val names = if (sortType == 3) List(n) { get(it).name } else emptyList()

    val indices = eu.kanade.tachiyomi.rust.RustCoreEngine.filterAndSortMediaItems(
        flagsBitmask = flags,
        filterModes = filterModes,
        sortType = sortType,
        sortDescending = anime.sortDescending(),
        sourceOrders = sourceOrders,
        numbers = numbers,
        uploadDates = dates,
        names = names,
    )
    return indices.map { get(it) }
}

/**
 * Applies the view filters to the list of episodes obtained from the database.
 * @return an observable of the list of episodes filtered and sorted.
 */
fun List<EpisodeList.Item>.applyFilters(anime: Anime, downloadedOnly: Boolean = false): Sequence<EpisodeList.Item> {
    if (isEmpty()) return emptySequence()
    val isLocalAnime = anime.isLocal()
    val sortType = animeSortCode(anime)
    val filterModes = intArrayOf(
        triMode(anime.unseenFilter),
        triMode(anime.bookmarkedFilter),
        triMode(anime.fillermarkedFilter),
        triMode(anime.downloadedFilter(downloadedOnly)),
    )
    val n = size
    val flags = IntArray(n) { i ->
        val item = get(i)
        val ep = item.episode
        var m = 0
        if (!ep.seen) m = m or 1
        if (ep.bookmark) m = m or 2
        if (ep.fillermark) m = m or 4
        if (item.isDownloaded || isLocalAnime) m = m or 8
        m
    }
    val emptyLong = LongArray(0)
    val sourceOrders = if (sortType == 0) LongArray(n) { get(it).episode.sourceOrder } else emptyLong
    val numbers = if (sortType == 1) DoubleArray(n) { get(it).episode.episodeNumber } else DoubleArray(0)
    val dates = if (sortType == 2) LongArray(n) { val e = get(it).episode; e.dateUploadOverride.takeIf { d -> d > 0 } ?: e.dateUpload } else emptyLong
    val names = if (sortType == 3) List(n) { get(it).episode.name } else emptyList()

    val indices = eu.kanade.tachiyomi.rust.RustCoreEngine.filterAndSortMediaItems(
        flagsBitmask = flags,
        filterModes = filterModes,
        sortType = sortType,
        sortDescending = anime.sortDescending(),
        sourceOrders = sourceOrders,
        numbers = numbers,
        uploadDates = dates,
        names = names,
    )
    return indices.asSequence().map { get(it) }
}
