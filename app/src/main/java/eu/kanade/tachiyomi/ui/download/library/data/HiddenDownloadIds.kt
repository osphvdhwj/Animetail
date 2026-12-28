package eu.kanade.tachiyomi.ui.download.library.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import tachiyomi.data.handlers.anime.AnimeDatabaseHandler
import tachiyomi.data.handlers.manga.MangaDatabaseHandler

/**
 * Titles assigned to hidden categories are excluded from Downloads.
 * Hidden categories are already part of the database schema, so this is query-only.
 */
internal fun AnimeDatabaseHandler.hiddenAnimeIds(): Flow<Set<Long>> =
    subscribeToList { animes_categoriesQueries.getHiddenAnimeIds() }
        .map { it.toSet() }
        .distinctUntilChanged()

internal fun MangaDatabaseHandler.hiddenMangaIds(): Flow<Set<Long>> =
    subscribeToList { mangas_categoriesQueries.getHiddenMangaIds() }
        .map { it.toSet() }
        .distinctUntilChanged()
