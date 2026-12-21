package eu.kanade.tachiyomi.ui.download.library.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import tachiyomi.data.handlers.anime.AnimeDatabaseHandler
import tachiyomi.data.handlers.manga.MangaDatabaseHandler

/**
 * Titles assigned to hidden categories are excluded from Downloads.
 *
 * The fork has hidden categories rather than the upstream preview's separate secret-category flag, so this reuses
 * the existing category visibility state without changing the database schema or category settings.
 */
internal fun AnimeDatabaseHandler.hiddenAnimeIds(): Flow<Set<Long>> =
    subscribeToList { animes_categoriesQueries.getHiddenAnimeIds() }
        .map { it.toSet() }
        .distinctUntilChanged()

internal fun MangaDatabaseHandler.hiddenMangaIds(): Flow<Set<Long>> =
    subscribeToList { mangas_categoriesQueries.getHiddenMangaIds() }
        .map { it.toSet() }
        .distinctUntilChanged()
