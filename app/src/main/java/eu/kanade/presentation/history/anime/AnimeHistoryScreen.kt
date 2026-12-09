package eu.kanade.presentation.history.anime

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import eu.kanade.domain.ui.model.HistorySwipeAction
import eu.kanade.presentation.components.relativeDateText
import eu.kanade.presentation.history.anime.components.AnimeHistoryItem
import eu.kanade.presentation.history.components.HistoryDateHeader
import eu.kanade.presentation.history.components.HistoryQuickFilterBar
import eu.kanade.presentation.history.components.HistoryTimeFilter
import eu.kanade.presentation.history.components.filterHistoryByTimeRange
import eu.kanade.presentation.theme.TachiyomiPreviewTheme
import eu.kanade.tachiyomi.ui.history.anime.AnimeHistoryViewModel
import kotlinx.collections.immutable.persistentListOf
import kotlinx.datetime.LocalDate
import tachiyomi.domain.history.anime.model.AnimeHistoryWithRelations
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.components.FastScrollLazyColumn
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.EmptyScreenAction
import tachiyomi.presentation.core.screens.LoadingScreen
import tachiyomi.presentation.core.util.plus

@Composable
fun AnimeHistoryScreen(
    state: AnimeHistoryViewModel.State,
    @Suppress("UNUSED_PARAMETER")
    snackbarHostState: SnackbarHostState,
    onClickCover: (animeId: Long) -> Unit,
    onClickResume: (animeId: Long, episodeId: Long) -> Unit,
    onClickFavorite: (animeId: Long) -> Unit,
    onDialogChange: (AnimeHistoryViewModel.Dialog?) -> Unit,
    onMarkSeen: (AnimeHistoryWithRelations, Boolean) -> Unit,
    onQuickRemove: ((AnimeHistoryWithRelations) -> Unit)? = null,
    onToggleFavorite: ((animeId: Long) -> Unit)? = null,
    onToggleSelect: ((historyId: Long) -> Unit)? = null,
    onCycleSortMode: () -> Unit = {},
    onSetSortMode: (Int) -> Unit = {},
    onToggleSelectDate: (LocalDate) -> Unit = {},
    onRetry: () -> Unit = {},
    searchQuery: String? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val list = state.list
    when {
        state.hasError -> {
            EmptyScreen(
                stringRes = MR.strings.internal_error,
                modifier = Modifier.padding(contentPadding),
                actions = persistentListOf(
                    EmptyScreenAction(
                        stringRes = MR.strings.action_retry,
                        icon = Icons.Outlined.Refresh,
                        onClick = onRetry,
                    ),
                ),
            )
        }

        list == null -> LoadingScreen(Modifier.padding(contentPadding))

        list.isEmpty() -> {
            val msg = if (!searchQuery.isNullOrEmpty()) {
                MR.strings.no_results_found
            } else {
                AYMR.strings.information_no_recent_anime
            }
            EmptyScreen(
                stringRes = msg,
                modifier = Modifier.padding(contentPadding),
            )
        }

        else -> {
            AnimeHistoryScreenContent(
                history = list,
                sortMode = state.sortMode,
                selectedIds = state.selectedIds,
                selectionMode = state.selectionMode,
                swipeRightAction = state.swipeRightAction,
                swipeLeftAction = state.swipeLeftAction,
                onCycleSortMode = onCycleSortMode,
                onSetSortMode = onSetSortMode,
                onToggleSelectDate = onToggleSelectDate,
                onQuickRemove = onQuickRemove,
                onToggleFavorite = onToggleFavorite?.let { handler -> { history -> handler(history.animeId) } },
                onToggleSelect = onToggleSelect?.let { handler -> { history -> handler(history.id) } },
                contentPadding = contentPadding + PaddingValues(top = 4.dp, bottom = 96.dp),
                onClickCover = { history -> onClickCover(history.animeId) },
                onClickResume = { history -> onClickResume(history.animeId, history.episodeId) },
                onClickDelete = { item -> onDialogChange(AnimeHistoryViewModel.Dialog.Delete(item)) },
                onClickFavorite = { history -> onClickFavorite(history.animeId) },
                onMarkSeen = onMarkSeen,
            )
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun AnimeHistoryScreenContent(
    history: List<AnimeHistoryUiModel>,
    sortMode: Int,
    selectedIds: Set<Long>,
    selectionMode: Boolean,
    swipeRightAction: HistorySwipeAction,
    swipeLeftAction: HistorySwipeAction,
    onCycleSortMode: () -> Unit,
    onSetSortMode: (Int) -> Unit,
    onToggleSelectDate: (LocalDate) -> Unit,
    contentPadding: PaddingValues,
    onClickCover: (AnimeHistoryWithRelations) -> Unit,
    onClickResume: (AnimeHistoryWithRelations) -> Unit,
    onClickDelete: (AnimeHistoryWithRelations) -> Unit,
    onClickFavorite: (AnimeHistoryWithRelations) -> Unit,
    onMarkSeen: (AnimeHistoryWithRelations, Boolean) -> Unit,
    onQuickRemove: ((AnimeHistoryWithRelations) -> Unit)?,
    onToggleFavorite: ((AnimeHistoryWithRelations) -> Unit)?,
    onToggleSelect: ((AnimeHistoryWithRelations) -> Unit)?,
) {
    var selectedFilter by rememberSaveable { mutableStateOf(HistoryTimeFilter.ALL) }
    var compactMode by rememberSaveable { mutableStateOf(false) }
    val filteredHistory = remember(history, selectedFilter) {
        filterHistoryByTimeRange(
            entries = history,
            filter = selectedFilter,
            headerDateOrNull = { (it as? AnimeHistoryUiModel.Header)?.date },
            isFavoriteItem = { (it as? AnimeHistoryUiModel.Item)?.item?.coverData?.isAnimeFavorite == true },
        )
    }
    val itemCount = remember(filteredHistory) {
        filteredHistory.count { it is AnimeHistoryUiModel.Item }
    }

    val seriesEntryCounts = remember(history) {
        history.filterIsInstance<AnimeHistoryUiModel.Item>()
            .groupingBy { it.item.animeId }
            .eachCount()
    }

    FastScrollLazyColumn(
        contentPadding = contentPadding,
    ) {
        stickyHeader(key = "history_quick_filters") {
            androidx.compose.material3.Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 1.dp,
            ) {
                HistoryQuickFilterBar(
                selectedFilter = selectedFilter,
                onSelectFilter = { selectedFilter = it },
                entryCount = itemCount,
                sortMode = sortMode,
                onCycleSortMode = onCycleSortMode,
                onSelectSortMode = onSetSortMode,
                compactMode = compactMode,
                onToggleCompactMode = { compactMode = !compactMode },
                )
            }
        }
        if (filteredHistory.isEmpty()) {
            item(key = "history_filter_empty", contentType = "empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(MR.strings.no_results_found),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            items(
            items = filteredHistory,
            key = {
                when (it) {
                    is AnimeHistoryUiModel.Header -> "header_${it.date}"
                    is AnimeHistoryUiModel.Item -> "item_${it.item.id}"
                }
            },
            contentType = {
                when (it) {
                    is AnimeHistoryUiModel.Header -> "header"
                    is AnimeHistoryUiModel.Item -> "item"
                }
            },
        ) { item ->
            when (item) {
                is AnimeHistoryUiModel.Header -> {
                    HistoryDateHeader(
                        modifier = Modifier.animateItem(),
                        text = relativeDateText(item.date),
                        onClick = { onToggleSelectDate(item.date) },
                    )
                }

                is AnimeHistoryUiModel.Item -> {
                    val value = item.item
                    AnimeHistoryItem(
                        modifier = Modifier.animateItem(),
                        history = value,
                        historyEntryCount = seriesEntryCounts[value.animeId] ?: 1,
                        compact = compactMode,
                        selected = value.id in selectedIds,
                        selectionMode = selectionMode,
                        swipeRightAction = swipeRightAction,
                        swipeLeftAction = swipeLeftAction,
                        onLongPress = onToggleSelect?.let { handler -> { handler(value) } },
                        onToggleFavorite = onToggleFavorite?.let { handler -> { handler(value) } },
                        onClickCover = { onClickCover(value) },
                        onClickResume = { onClickResume(value) },
                        onClickDelete = { onClickDelete(value) },
                        onClickFavorite = { onClickFavorite(value) },
                        onMarkSeen = { onMarkSeen(value, it) },
                        onQuickRemove = onQuickRemove?.let { handler -> { handler(value) } },
                    )
                }
            }
        }
        }
    }
}

sealed interface AnimeHistoryUiModel {
    data class Header(val date: LocalDate) : AnimeHistoryUiModel
    data class Item(val item: AnimeHistoryWithRelations) : AnimeHistoryUiModel
}

@PreviewLightDark
@Composable
internal fun HistoryScreenPreviews(
    @PreviewParameter(AnimeHistoryViewModelStateProvider::class)
    historyState: AnimeHistoryViewModel.State,
) {
    TachiyomiPreviewTheme {
        AnimeHistoryScreen(
            state = historyState,
            snackbarHostState = SnackbarHostState(),
            searchQuery = null,
            onClickCover = {},
            onClickResume = { _, _ -> run {} },
            onDialogChange = {},
            onClickFavorite = {},
            onMarkSeen = { _, _ -> },
        )
    }
}
