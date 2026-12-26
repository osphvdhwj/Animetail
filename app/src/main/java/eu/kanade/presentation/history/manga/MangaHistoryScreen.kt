package eu.kanade.presentation.history.manga

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import eu.kanade.presentation.history.components.writeHistoryExport
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import eu.kanade.domain.ui.model.HistorySwipeAction
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.history.components.HistoryDateHeader
import eu.kanade.presentation.history.components.HistoryContinueWatchingItem
import eu.kanade.presentation.history.components.HistoryContinueWatchingRow
import eu.kanade.presentation.history.components.shouldShowHistoryContinueRow
import eu.kanade.presentation.history.components.HistoryQuickFilterBar
import eu.kanade.presentation.history.components.HistoryTimeFilter
import eu.kanade.presentation.history.components.filterHistoryByTimeRange
import eu.kanade.presentation.history.components.historyDateLabel
import eu.kanade.presentation.history.manga.components.MangaHistoryItem
import eu.kanade.presentation.theme.TachiyomiPreviewTheme
import eu.kanade.presentation.util.rememberIs24HourSystem
import eu.kanade.tachiyomi.ui.history.manga.MangaHistoryViewModel
import kotlinx.collections.immutable.persistentListOf
import kotlinx.datetime.LocalDate
import tachiyomi.domain.history.manga.model.MangaHistoryWithRelations
import tachiyomi.domain.history.model.HistoryUsageStats
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.FastScrollLazyColumn
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.EmptyScreenAction
import tachiyomi.presentation.core.screens.LoadingScreen
import tachiyomi.presentation.core.util.plus

@Composable
fun MangaHistoryScreen(
    state: MangaHistoryViewModel.State,
    snackbarHostState: SnackbarHostState,
    onClickCover: (mangaId: Long) -> Unit,
    onClickResume: (mangaId: Long, chapterId: Long) -> Unit,
    onClickFavorite: (mangaId: Long) -> Unit,
    onDialogChange: (MangaHistoryViewModel.Dialog?) -> Unit,
    onMarkRead: (MangaHistoryWithRelations, Boolean) -> Unit,
    onQuickRemove: ((MangaHistoryWithRelations) -> Unit)? = null,
    onToggleFavorite: ((mangaId: Long) -> Unit)? = null,
    onToggleSelectedFavorites: () -> Unit = {},
    onToggleSelect: ((historyId: Long) -> Unit)? = null,
    onToggleAllSelection: () -> Unit = {},
    onMarkSelected: () -> Unit = {},
    onRemoveSelected: () -> Unit = {},
    onClearSelection: () -> Unit = {},
    onCycleSortMode: () -> Unit = {},
    onSetSortMode: (Int) -> Unit = {},
    onToggleSelectDate: (LocalDate) -> Unit = {},
    onRetry: () -> Unit = {},
    onClearAll: () -> Unit = {},
    searchQuery: String? = null,
    sourceNameForId: (Long) -> String = { it.toString() },
    onToggleHideCompleted: () -> Unit = {},
    onSetRelativeDates: (Boolean) -> Unit = {},
    onSetGroupingMode: (Int) -> Unit = {},
    onSetCollapsedGroups: (Set<String>) -> Unit = {},
    onSetTapResumes: (Boolean) -> Unit = {},
    onSetAutoCleanupDays: (Int) -> Unit = {},
    onRestoreRecentlyDeleted: (Long) -> Unit = {},
    onLoadMore: () -> Unit = {},
    onUpdateSearchQuery: (String?) -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val list = state.list
    val context = LocalContext.current
    val exportScope = rememberCoroutineScope()
    var pendingJson by remember { mutableStateOf("") }
    var pendingCsv by remember { mutableStateOf("") }
    val jsonExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            val content = pendingJson
            exportScope.launch {
                try {
                    writeHistoryExport(context, uri, content)
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    snackbarHostState.showSnackbar("Couldn't export Manga History: ${error.localizedMessage ?: "destination unavailable"}")
                }
            }
        }
    }
    val csvExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            val content = pendingCsv
            exportScope.launch {
                try {
                    writeHistoryExport(context, uri, content)
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    snackbarHostState.showSnackbar("Couldn't export Manga History: ${error.localizedMessage ?: "destination unavailable"}")
                }
            }
        }
    }
    val exportJson = {
        pendingJson = buildMangaHistoryJson(list.orEmpty())
        jsonExportLauncher.launch("manga-history.json")
    }
    val exportCsv = {
        pendingCsv = buildMangaHistoryCsv(list.orEmpty())
        csvExportLauncher.launch("manga-history.csv")
    }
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
                MR.strings.information_no_recent_manga
            }
            EmptyScreen(
                stringRes = msg,
                modifier = Modifier.padding(contentPadding),
            )
        }

        else -> {
            MangaHistoryScreenContent(
                history = list,
                sourceNameForId = sourceNameForId,
                hideCompleted = state.hideCompleted,
                onToggleHideCompleted = onToggleHideCompleted,
                relativeDates = state.relativeDates,
                onSetRelativeDates = onSetRelativeDates,
                groupingMode = state.groupingMode,
                onSetGroupingMode = onSetGroupingMode,
                collapsedGroups = state.collapsedGroups,
                onSetCollapsedGroups = onSetCollapsedGroups,
                tapResumes = state.tapResumes,
                onSetTapResumes = onSetTapResumes,
                autoCleanupDays = state.autoCleanupDays,
                onSetAutoCleanupDays = onSetAutoCleanupDays,
                recentlyDeleted = state.recentlyDeleted,
                weeklyUsageStats = state.weeklyUsageStats,
                monthlyUsageStats = state.monthlyUsageStats,
                onRestoreRecentlyDeleted = onRestoreRecentlyDeleted,
                onLoadMore = onLoadMore,
                onUpdateSearchQuery = onUpdateSearchQuery,
                onExportJson = exportJson,
                onExportCsv = exportCsv,
                sortMode = state.sortMode,
                selectedIds = state.selectedIds,
                selectionMode = state.selectionMode,
                swipeRightAction = state.swipeRightAction,
                swipeLeftAction = state.swipeLeftAction,
                onCycleSortMode = onCycleSortMode,
                onSetSortMode = onSetSortMode,
                onToggleSelectDate = onToggleSelectDate,
                onClearAll = onClearAll,
                onQuickRemove = onQuickRemove,
                onToggleFavorite = onToggleFavorite?.let { handler -> { history -> handler(history.mangaId) } },
                onToggleSelectedFavorites = onToggleSelectedFavorites,
                onToggleSelect = onToggleSelect?.let { handler -> { history -> handler(history.id) } },
                onToggleAllSelection = onToggleAllSelection,
                onMarkSelected = onMarkSelected,
                onRemoveSelected = onRemoveSelected,
                onClearSelection = onClearSelection,
                contentPadding = contentPadding + PaddingValues(top = DS.Spacing.xs, bottom = DS.navIslandBottomClearance),
                onClickCover = { history -> onClickCover(history.mangaId) },
                onClickResume = { history -> onClickResume(history.mangaId, history.chapterId) },
                onClickDelete = { item -> onDialogChange(MangaHistoryViewModel.Dialog.Delete(item)) },
                onClickFavorite = { history -> onClickFavorite(history.mangaId) },
                onMarkRead = onMarkRead,
            )
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class)
private fun MangaHistoryScreenContent(
    history: List<MangaHistoryUiModel>,
    sourceNameForId: (Long) -> String,
    hideCompleted: Boolean,
    onToggleHideCompleted: () -> Unit,
    relativeDates: Boolean,
    onSetRelativeDates: (Boolean) -> Unit,
    groupingMode: Int,
    onSetGroupingMode: (Int) -> Unit,
    collapsedGroups: Set<String>,
    onSetCollapsedGroups: (Set<String>) -> Unit,
    tapResumes: Boolean,
    onSetTapResumes: (Boolean) -> Unit,
    autoCleanupDays: Int,
    onSetAutoCleanupDays: (Int) -> Unit,
    recentlyDeleted: List<MangaHistoryWithRelations>,
    weeklyUsageStats: HistoryUsageStats,
    monthlyUsageStats: HistoryUsageStats,
    onRestoreRecentlyDeleted: (Long) -> Unit,
    onLoadMore: () -> Unit,
    onUpdateSearchQuery: (String?) -> Unit,
    onExportJson: () -> Unit,
    onExportCsv: () -> Unit,
    sortMode: Int,
    selectedIds: Set<Long>,
    selectionMode: Boolean,
    swipeRightAction: HistorySwipeAction,
    swipeLeftAction: HistorySwipeAction,
    onCycleSortMode: () -> Unit,
    onSetSortMode: (Int) -> Unit,
    onToggleSelectDate: (LocalDate) -> Unit,
    onClearAll: () -> Unit,
    contentPadding: PaddingValues,
    onClickCover: (MangaHistoryWithRelations) -> Unit,
    onClickResume: (MangaHistoryWithRelations) -> Unit,
    onClickDelete: (MangaHistoryWithRelations) -> Unit,
    onClickFavorite: (MangaHistoryWithRelations) -> Unit,
    onMarkRead: (MangaHistoryWithRelations, Boolean) -> Unit,
    onQuickRemove: ((MangaHistoryWithRelations) -> Unit)?,
    onToggleFavorite: ((MangaHistoryWithRelations) -> Unit)?,
    onToggleSelectedFavorites: () -> Unit,
    onToggleSelect: ((MangaHistoryWithRelations) -> Unit)?,
    onToggleAllSelection: () -> Unit,
    onMarkSelected: () -> Unit,
    onRemoveSelected: () -> Unit,
    onClearSelection: () -> Unit,
) {
    var selectedFilter by rememberSaveable { mutableStateOf(HistoryTimeFilter.ALL) }
    var compactMode by rememberSaveable { mutableStateOf(false) }
    var searchActive by rememberSaveable { mutableStateOf(false) }
    var inlineSearchQuery by rememberSaveable { mutableStateOf("") }
    var selectedSourceId by rememberSaveable { mutableStateOf<Long?>(null) }
    val sourceOptions = remember(history, sourceNameForId) {
        history.filterIsInstance<MangaHistoryUiModel.Item>()
            .map { it.item.coverData.sourceId to sourceNameForId(it.item.coverData.sourceId) }
            .distinctBy { it.first }
            .sortedBy { it.second.lowercase() }
    }
    BackHandler(enabled = searchActive) {
        searchActive = false
        inlineSearchQuery = ""
        onUpdateSearchQuery(null)
    }
    val filteredHistory = remember(history, selectedFilter, inlineSearchQuery, sourceNameForId, hideCompleted, selectedSourceId) {
        val timeFiltered = filterHistoryByTimeRange(
            entries = history,
            filter = selectedFilter,
            headerDateOrNull = { (it as? MangaHistoryUiModel.Header)?.date },
            isFavoriteItem = { (it as? MangaHistoryUiModel.Item)?.item?.coverData?.isMangaFavorite == true },
            isCompletedItem = { (it as? MangaHistoryUiModel.Item)?.item?.isRead == true },
        )
        val completionFiltered = if (hideCompleted) {
            filterHistoryByTimeRange(
                entries = timeFiltered,
                filter = HistoryTimeFilter.IN_PROGRESS,
                headerDateOrNull = { (it as? MangaHistoryUiModel.Header)?.date },
                isCompletedItem = { (it as? MangaHistoryUiModel.Item)?.item?.isRead == true },
            )
        } else {
            timeFiltered
        }
        val sourceFiltered = if (selectedSourceId == null) completionFiltered else buildList {
            var pendingHeader: MangaHistoryUiModel.Header? = null
            completionFiltered.forEach { entry ->
                when (entry) {
                    is MangaHistoryUiModel.Header -> pendingHeader = entry
                    is MangaHistoryUiModel.Item -> if (entry.item.coverData.sourceId == selectedSourceId) {
                        pendingHeader?.let(::add)
                        pendingHeader = null
                        add(entry)
                    }
                }
            }
        }
        val query = inlineSearchQuery.trim()
        if (query.isEmpty()) sourceFiltered else buildList {
            var pendingHeader: MangaHistoryUiModel.Header? = null
            sourceFiltered.forEach { entry ->
                when (entry) {
                    is MangaHistoryUiModel.Header -> pendingHeader = entry
                    is MangaHistoryUiModel.Item -> {
                        val item = entry.item
                        val matches = item.title.contains(query, true) || item.chapterName.contains(query, true) || item.chapterNumber.toString().contains(query, true) ||
                            sourceNameForId(item.coverData.sourceId).contains(query, true) || item.coverData.sourceId.toString().contains(query, true)
                        if (matches) { pendingHeader?.let(::add); pendingHeader = null; add(entry) }
                    }
                }
            }
        }
    }

    val continueWatchingItems = remember(history, onClickResume) {
        buildMangaContinueReadingItems(history, onClickResume)
    }

    val historyListState = rememberLazyListState()
    LaunchedEffect(historyListState, filteredHistory.size) {
        snapshotFlow {
            val layout = historyListState.layoutInfo
            (layout.visibleItemsInfo.lastOrNull()?.index ?: -1) to layout.totalItemsCount
        }.collect { (lastVisible, totalItems) ->
            if (totalItems > 0 && lastVisible >= totalItems - 8) onLoadMore()
        }
    }
    val groupCounts = remember(filteredHistory) {
        buildMap<String, Int> {
            var activeGroup: String? = null
            filteredHistory.forEach { entry ->
                when (entry) {
                    is MangaHistoryUiModel.Header -> activeGroup = "${entry.groupingMode}:${entry.date}"
                    is MangaHistoryUiModel.Item -> activeGroup?.let { key -> put(key, (get(key) ?: 0) + 1) }
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (selectionMode) {
            androidx.compose.material3.Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = DS.elevationSubtle,
            ) {
                val selectedItems = history
                    .filterIsInstance<MangaHistoryUiModel.Item>()
                    .map { it.item }
                    .filter { it.id in selectedIds }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = DS.Spacing.sm, vertical = DS.Spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${selectedIds.size} selected",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = DS.Spacing.xs),
                    )
                    TextButton(onClick = onToggleAllSelection) {
                        Text(if (selectedIds.size == history.count { it is MangaHistoryUiModel.Item }) "Deselect all" else "Select all")
                    }
                    TextButton(
                        onClick = onToggleSelectedFavorites,
                        enabled = selectedItems.isNotEmpty() && onToggleFavorite != null,
                    ) {
                        Text("Toggle favorite")
                    }
                    TextButton(onClick = onMarkSelected, enabled = selectedItems.isNotEmpty()) {
                        Text("Mark read")
                    }
                    TextButton(onClick = onRemoveSelected, enabled = selectedItems.isNotEmpty()) {
                        Text("Delete")
                    }
                    TextButton(onClick = onClearSelection) {
                        Text("Done")
                    }
                }
            }
        } else {
            androidx.compose.material3.Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = DS.elevationSubtle,
            ) {
                HistoryQuickFilterBar(
                    selectedFilter = selectedFilter,
                    onSelectFilter = { selectedFilter = it },
                    onClearAll = onClearAll,
                    sortMode = sortMode,
                    onCycleSortMode = onCycleSortMode,
                    onSelectSortMode = onSetSortMode,
                    compactMode = compactMode,
                    onToggleCompactMode = { compactMode = !compactMode },
                    hideCompleted = hideCompleted,
                    onToggleHideCompleted = onToggleHideCompleted,
                    relativeDates = relativeDates,
                    onSetRelativeDates = onSetRelativeDates,
                    groupingMode = groupingMode,
                    onSelectGroupingMode = onSetGroupingMode,
                    tapResumes = tapResumes,
                    onSetTapResumes = onSetTapResumes,
                    cleanupDays = autoCleanupDays,
                    onSetAutoCleanupDays = onSetAutoCleanupDays,
                    recentlyDeletedItems = recentlyDeleted.map { it.id to "${it.title} · Chapter ${it.chapterNumber}" },
                    onRestoreRecentlyDeleted = onRestoreRecentlyDeleted,
                    searchActive = searchActive,
                    searchQuery = inlineSearchQuery,
                    onSearchActiveChange = { searchActive = it },
                    onSearchQueryChange = { inlineSearchQuery = it; onUpdateSearchQuery(it.ifBlank { null }) },
                    sourceOptions = sourceOptions,
                    selectedSourceId = selectedSourceId,
                    onSelectSource = { selectedSourceId = it },
                    onExportJson = onExportJson,
                    onExportCsv = onExportCsv,
                )
            }
        }
        FastScrollLazyColumn(
            modifier = Modifier.weight(1f),
            state = historyListState,
            contentPadding = contentPadding,
        ) {
        if (shouldShowHistoryContinueRow(selectionMode, continueWatchingItems)) {
            item(key = "history_continue_watching", contentType = "continue_watching") {
                HistoryContinueWatchingRow(items = continueWatchingItems, heading = "Continue reading")
            }
        }
        if (weeklyUsageStats.entryCount > 0 || monthlyUsageStats.entryCount > 0) {
            item(key = "history_usage_summary", contentType = "summary") {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = DS.Spacing.lg, vertical = DS.Spacing.xs),
                ) {
                    if (weeklyUsageStats.entryCount > 0) {
                        val weeklyDuration = weeklyUsageStats.duration / 60000L
                        Text(
                            text = if (weeklyUsageStats.duration > 0L) {
                                "This week · ${weeklyUsageStats.entryCount} chapters · ${weeklyDuration}m recorded reading time"
                            } else {
                                "This week · ${weeklyUsageStats.entryCount} chapters"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    if (monthlyUsageStats.entryCount > 0) {
                        Text(
                            text = "This month · ${monthlyUsageStats.entryCount} chapters · ${monthlyUsageStats.duration / 60000L}m recorded reading time",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        if (filteredHistory.isEmpty()) {
            item(key = "history_filter_empty", contentType = "empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = DS.Spacing.xxl, vertical = DS.Spacing.xxxl),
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
            var activeGroupKey: String? = null
            filteredHistory.forEach { entry ->
                when (entry) {
                    is MangaHistoryUiModel.Header -> {
                        val groupKey = "${entry.groupingMode}:${entry.date}"
                        activeGroupKey = groupKey
                        stickyHeader(key = "history_date_${entry.date}") {
                            val label = historyGroupLabel(entry.date, entry.groupingMode, relativeDates)
                            val collapsed = groupKey in collapsedGroups
                            androidx.compose.material3.Surface(color = MaterialTheme.colorScheme.surface) {
                                HistoryDateHeader(
                                    text = if (collapsed) "$label · ${groupCounts[groupKey] ?: 0} items" else label,
                                    onClick = {
                                        onSetCollapsedGroups(
                                            if (groupKey in collapsedGroups) collapsedGroups - groupKey else collapsedGroups + groupKey,
                                        )
                                    },
                                    alternateText = historyDateLabel(entry.date, false),
                                    onLongClick = { onToggleSelectDate(entry.date) },
                                )
                            }
                        }
                    }
                    is MangaHistoryUiModel.Item -> if (activeGroupKey !in collapsedGroups) item(key = "item_${entry.item.id}", contentType = "item") {
                        val value = entry.item
                        MangaHistoryItem(
                            modifier = Modifier.animateItem(),
                            history = value,
                            compact = compactMode,
                            selected = value.id in selectedIds,
                            selectionMode = selectionMode,
                            swipeRightAction = HistorySwipeAction.TOGGLE_LIBRARY,
                            swipeLeftAction = HistorySwipeAction.REMOVE_FROM_HISTORY,
                            onLongPress = onToggleSelect?.let { handler -> { handler(value) } },
                            onToggleFavorite = onToggleFavorite?.let { handler -> { handler(value) } },
                            onClickCover = { onClickCover(value) },
                            onClickResume = { onClickResume(value) },
                            tapResumes = tapResumes,
                            onClickDelete = { onClickDelete(value) },
                            onClickFavorite = { onClickFavorite(value) },
                            onMarkRead = { onMarkRead(value, it) },
                            onQuickRemove = onQuickRemove?.let { handler -> { handler(value) } },
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun historyGroupLabel(date: LocalDate, groupingMode: Int, relativeDates: Boolean): String = when (groupingMode) {
    1 -> "Week of ${historyDateLabel(date, false)}"
    2 -> listOf("", "January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")[date.monthNumber] + " " + date.year
    else -> historyDateLabel(date, relativeDates)
}

sealed interface MangaHistoryUiModel {
    data class Header(val date: LocalDate, val groupingMode: Int = 0) : MangaHistoryUiModel
    data class Item(val item: MangaHistoryWithRelations) : MangaHistoryUiModel
}

@PreviewLightDark
@Composable
internal fun HistoryScreenPreviews(
    @PreviewParameter(MangaHistoryScreenModelStateProvider::class)
    historyState: MangaHistoryViewModel.State,
) {
    TachiyomiPreviewTheme {
        MangaHistoryScreen(
            state = historyState,
            snackbarHostState = SnackbarHostState(),
            searchQuery = null,
            onClickCover = {},
            onClickResume = { _, _ -> run {} },
            onDialogChange = {},
            onClickFavorite = {},
            onMarkRead = { _, _ -> },
        )
    }
}

private val historyExportJson = Json { prettyPrint = true }


internal fun buildMangaContinueReadingItems(
    history: List<MangaHistoryUiModel>,
    onClickResume: (MangaHistoryWithRelations) -> Unit,
): List<HistoryContinueWatchingItem> = history
    .filterIsInstance<MangaHistoryUiModel.Item>()
    .map { it.item }
    .asSequence()
    .filter { !it.isRead }
    .sortedByDescending { it.readAt?.time ?: Long.MIN_VALUE }
    .distinctBy { it.mangaId }
    .take(5)
    .map { item ->
        HistoryContinueWatchingItem(
            key = item.mangaId.toString(),
            title = item.title,
            subtitle = item.chapterName.takeIf { it.isNotBlank() } ?: "Chapter ${item.chapterNumber}",
            coverData = item.coverData,
            progress = null,
            onClick = { onClickResume(item) },
        )
    }
    .toList()

internal fun buildMangaHistoryJson(entries: List<MangaHistoryUiModel>): String {
    val items = buildJsonArray {
        entries.filterIsInstance<MangaHistoryUiModel.Item>().forEach { row ->
            val item = row.item
            add(
                buildJsonObject {
                    put("id", item.id)
                    put("mangaId", item.mangaId)
                    put("chapterId", item.chapterId)
                    put("title", item.title)
                    put("chapterNumber", item.chapterNumber)
                    put("chapterName", item.chapterName)
                    put("sourceId", item.coverData.sourceId)
                    put("timestamp", item.readAt?.time ?: 0L)
                    put("completed", item.isRead)
                },
            )
        }
    }
    return historyExportJson.encodeToString(
        buildJsonObject {
            put("version", 1)
            put("mediaType", "manga")
            put("items", items)
        },
    )
}

internal fun buildMangaHistoryCsv(entries: List<MangaHistoryUiModel>): String = buildString {
    appendLine("id,mangaId,title,chapterId,chapterNumber,chapterName,sourceId,timestamp,completed")
    entries.filterIsInstance<MangaHistoryUiModel.Item>().forEach { row ->
        val item = row.item
        append(item.id).append(',').append(item.mangaId).append(',')
        append(item.title.toHistoryCsvField()).append(',').append(item.chapterId).append(',')
        append(item.chapterNumber).append(',').append(item.chapterName.toHistoryCsvField()).append(',')
        append(item.coverData.sourceId).append(',').append(item.readAt?.time ?: 0L).append(',')
        appendLine(item.isRead)
    }
}

private fun String.toHistoryCsvField(): String = "\"" + replace("\"", "\"\"") + "\""
