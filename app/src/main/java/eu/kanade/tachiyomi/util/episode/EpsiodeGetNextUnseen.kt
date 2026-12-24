package eu.kanade.tachiyomi.util.episode

import eu.kanade.domain.items.episode.model.applyFilters
import eu.kanade.tachiyomi.data.download.anime.AnimeDownloadManager
import eu.kanade.tachiyomi.ui.entries.anime.EpisodeList
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.items.episode.model.Episode

/** Gets next unseen episode with filters and sorting applied. */
fun List<Episode>.getNextUnseen(anime: Anime, downloadManager: AnimeDownloadManager): Episode? =
    applyFilters(anime, downloadManager).toList().let { episodes ->
        val index = eu.kanade.tachiyomi.rust.RustCoreEngine.findNextUnseenIndex(
            IntArray(episodes.size) { if (episodes[it].seen) 1 else 0 }, anime.sortDescending(),
        )
        episodes.getOrNull(index)
    }

/** Gets next unseen episode with filters and sorting applied. */
fun List<EpisodeList.Item>.getNextUnseen(anime: Anime): Episode? =
    applyFilters(anime).toList().let { episodes ->
        val index = eu.kanade.tachiyomi.rust.RustCoreEngine.findNextUnseenIndex(
            IntArray(episodes.size) { if (episodes[it].episode.seen) 1 else 0 }, anime.sortDescending(),
        )
        episodes.getOrNull(index)?.episode
    }

/** Returns unseen episodes in the filtered anime watch order. */
fun List<Episode>.getUnseenInWatchOrder(anime: Anime, downloadManager: AnimeDownloadManager): List<Episode> =
    applyFilters(anime, downloadManager).filterNot { it.seen }.toList()
