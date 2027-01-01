package eu.kanade.presentation.library.anime

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.util.fastAny
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.library.components.DownloadsBadge
import eu.kanade.presentation.library.components.EntryListItem
import eu.kanade.presentation.library.components.GlobalSearchItem
import eu.kanade.presentation.library.components.LanguageBadge
import eu.kanade.presentation.library.components.UnviewedBadge
import eu.kanade.tachiyomi.ui.library.anime.AnimeLibraryItem
import tachiyomi.domain.entries.anime.model.AnimeCover
import tachiyomi.domain.library.anime.LibraryAnime
import tachiyomi.presentation.core.components.FastScrollLazyColumn
import tachiyomi.presentation.core.design.LocalIosMode
import tachiyomi.presentation.core.design.iosStaggerEntrance
import tachiyomi.presentation.core.util.plus

@Composable
internal fun AnimeLibraryList(
    items: List<AnimeLibraryItem>,
    entries: Int,
    containerHeight: Int,
    contentPadding: PaddingValues,
    selection: List<LibraryAnime>,
    onClick: (LibraryAnime) -> Unit,
    onLongClick: (LibraryAnime) -> Unit,
    onClickContinueWatching: ((LibraryAnime) -> Unit)?,
    searchQuery: String?,
    onGlobalSearchClicked: () -> Unit,
) {
    FastScrollLazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding + PaddingValues(vertical = DS.Spacing.libraryListInset),
    ) {
        item {
            if (!searchQuery.isNullOrEmpty()) {
                GlobalSearchItem(
                    modifier = Modifier.fillMaxWidth(),
                    searchQuery = searchQuery,
                    onClick = onGlobalSearchClicked,
                )
            }
        }

        itemsIndexed(
            items = items,
            key = { _, item -> item.libraryAnime.id },
            contentType = { _, _ -> "anime_library_list_item" },
        ) { index, libraryItem ->
            val iosConfig = LocalIosMode.current
            Box(
                modifier = Modifier
                    .then(if (iosConfig.motionActive) Modifier.animateItem() else Modifier)
                    .iosStaggerEntrance(index, key = searchQuery),
            ) {
                val anime = libraryItem.libraryAnime.anime
                EntryListItem(
                    isSelected = selection.fastAny { it.id == libraryItem.libraryAnime.id },
                    title = anime.title,
                    coverData = AnimeCover(
                        animeId = anime.id,
                        sourceId = anime.source,
                        isAnimeFavorite = anime.favorite,
                        url = anime.thumbnailUrl,
                        lastModified = anime.coverLastModified,
                    ),
                    badge = {
                        DownloadsBadge(count = libraryItem.downloadCount)
                        UnviewedBadge(count = libraryItem.unseenCount)
                        LanguageBadge(
                            isLocal = libraryItem.isLocal,
                            sourceLanguage = libraryItem.badges.sourceLanguage,
                        )
                    },
                    onLongClick = { onLongClick(libraryItem.libraryAnime) },
                    onClick = { onClick(libraryItem.libraryAnime) },
                    onClickContinueViewing = if (onClickContinueWatching != null && libraryItem.unseenCount > 0) {
                        { onClickContinueWatching(libraryItem.libraryAnime) }
                    } else {
                        null
                    },
                    entries = entries,
                    containerHeight = containerHeight,
                )
            }
        }
    }
}
