package eu.kanade.presentation.library.components

import androidx.compose.foundation.layout.padding

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.FlipToBack
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.presentation.components.SearchToolbar
import eu.kanade.presentation.components.SegmentedPillOption
import eu.kanade.presentation.components.SegmentedPillSwitcher
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.Pill
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.theme.active

@Composable
fun LibraryToolbar(
    hasActiveFilters: Boolean,
    selectedCount: Int,
    title: LibraryToolbarTitle,
    onClickUnselectAll: () -> Unit,
    onClickSelectAll: () -> Unit,
    onClickInvertSelection: () -> Unit,
    onClickFilter: () -> Unit,
    onClickReshuffle: (() -> Unit)? = null,
    onClickRefresh: () -> Unit,
    onClickGlobalUpdate: () -> Unit,
    onClickCheckEveryEntry: (() -> Unit)? = null,
    onClickOpenRandomEntry: () -> Unit,
    onClickSyncNow: (() -> Unit)?,
    onClickReindexDownloads: () -> Unit,
    categoryName: String? = null,
    searchQuery: String?,
    onSearchQueryChange: (String?) -> Unit,
    scrollBehavior: TopAppBarScrollBehavior?,
    navigateUp: (() -> Unit)? = null,
    mediaSwitcher: (@Composable () -> Unit)? = null,
    isUngrouped: Boolean = false,
) = when {
    selectedCount > 0 -> LibrarySelectionToolbar(
        selectedCount = selectedCount,
        onClickUnselectAll = onClickUnselectAll,
        onClickSelectAll = onClickSelectAll,
        onClickInvertSelection = onClickInvertSelection,
    )

    else -> LibraryRegularToolbar(
        title = title,
        hasFilters = hasActiveFilters,
        searchQuery = searchQuery,
        onSearchQueryChange = onSearchQueryChange,
        onClickFilter = onClickFilter,
        onClickReshuffle = onClickReshuffle,
        onClickRefresh = onClickRefresh,
        onClickGlobalUpdate = onClickGlobalUpdate,
        onClickCheckEveryEntry = onClickCheckEveryEntry,
        onClickOpenRandomEntry = onClickOpenRandomEntry,
        onClickSyncNow = onClickSyncNow,
        onClickReindexDownloads = onClickReindexDownloads,
        categoryName = categoryName,
        scrollBehavior = scrollBehavior,
        navigateUp = navigateUp,
        mediaSwitcher = mediaSwitcher,
        isUngrouped = isUngrouped,
    )
}

@Composable
private fun LibraryRegularToolbar(
    title: LibraryToolbarTitle,
    hasFilters: Boolean,
    searchQuery: String?,
    onSearchQueryChange: (String?) -> Unit,
    onClickFilter: () -> Unit,
    onClickReshuffle: (() -> Unit)?,
    onClickRefresh: () -> Unit,
    onClickGlobalUpdate: () -> Unit,
    onClickCheckEveryEntry: (() -> Unit)?,
    onClickOpenRandomEntry: () -> Unit,
    onClickSyncNow: (() -> Unit)?,
    onClickReindexDownloads: () -> Unit,
    categoryName: String?,
    scrollBehavior: TopAppBarScrollBehavior?,
    navigateUp: (() -> Unit)?,
    mediaSwitcher: (@Composable () -> Unit)? = null,
    isUngrouped: Boolean = false,
) {
    val pillAlpha = if (isSystemInDarkTheme()) 0.12f else 0.08f
    SearchToolbar(
        modifier = if (isUngrouped) Modifier.padding(horizontal = 16.dp) else Modifier,
        titleContent = {
            if (mediaSwitcher != null) {
                mediaSwitcher()
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title.text,
                        maxLines = 1,
                        modifier = Modifier.weight(1f, false),
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (title.numberOfEntries != null) {
                        Pill(
                            text = "${title.numberOfEntries}",
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = pillAlpha),
                            fontSize = MaterialTheme.typography.labelLarge.fontSize,
                        )
                    }
                }
            }
        },
        searchQuery = searchQuery,
        onChangeSearchQuery = onSearchQueryChange,
        actions = {
            val filterTint = if (hasFilters) MaterialTheme.colorScheme.active else LocalContentColor.current
            AppBarActions(
                listOfNotNull(
                    onClickReshuffle?.let {
                        AppBar.Action(
                            title = stringResource(TLMR.strings.action_reshuffle_library),
                            icon = Icons.Outlined.Shuffle,
                            onClick = it,
                        )
                    },
                    AppBar.Action(
                        title = stringResource(MR.strings.action_filter),
                        icon = Icons.Outlined.FilterList,
                        iconTint = filterTint,
                        onClick = onClickFilter,
                    ),
                ),
            )
            LibraryOverflowMenu(
                categoryName = categoryName,
                onUpdateLibrary = onClickGlobalUpdate,
                onUpdateCategory = onClickRefresh,
                onCheckEveryEntry = onClickCheckEveryEntry,
                onSyncLibrary = onClickSyncNow,
                onReindexDownloads = onClickReindexDownloads,
                onOpenRandomEntry = onClickOpenRandomEntry,
            )
        },
        scrollBehavior = scrollBehavior,
        navigateUp = navigateUp,
    )
}

@Composable
private fun LibrarySelectionToolbar(
    selectedCount: Int,
    onClickUnselectAll: () -> Unit,
    onClickSelectAll: () -> Unit,
    onClickInvertSelection: () -> Unit,
) {
    AppBar(
        titleContent = { Text(text = "$selectedCount") },
        actions = {
            AppBarActions(
                listOf(
                    AppBar.Action(
                        title = stringResource(MR.strings.action_select_all),
                        icon = Icons.Outlined.SelectAll,
                        onClick = onClickSelectAll,
                    ),
                    AppBar.Action(
                        title = stringResource(MR.strings.action_select_inverse),
                        icon = Icons.Outlined.FlipToBack,
                        onClick = onClickInvertSelection,
                    ),
                ),
            )
        },
        isActionMode = true,
        onCancelActionMode = onClickUnselectAll,
    )
}

@Immutable
data class LibraryToolbarTitle(
    val text: String,
    val numberOfEntries: Int? = null,
)

@Composable
fun LibraryMediaSwitcher(
    isAnime: Boolean,
    onSelectAnime: () -> Unit,
    onSelectManga: () -> Unit,
    animeCount: Int? = null,
    mangaCount: Int? = null,
    modifier: Modifier = Modifier,
) {
    val options = remember(isAnime, animeCount, mangaCount) {
        listOf(
            SegmentedPillOption(
                label = "Anime",
                icon = Icons.Outlined.Movie,
                count = if (isAnime) animeCount?.takeIf { it > 0 } else null,
            ),
            SegmentedPillOption(
                label = "Manga",
                icon = Icons.Outlined.AutoStories,
                count = if (!isAnime) mangaCount?.takeIf { it > 0 } else null,
            ),
        )
    }
    SegmentedPillSwitcher(
        selectedIndex = if (isAnime) 0 else 1,
        options = options,
        onSelect = { index ->
            if (index == 0) onSelectAnime() else onSelectManga()
        },
        modifier = modifier,
        selectedContentColor = Color.White,
        unselectedContentColor = Color.White,
    )
}
