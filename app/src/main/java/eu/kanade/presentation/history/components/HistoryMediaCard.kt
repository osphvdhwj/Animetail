package eu.kanade.presentation.history.components

import androidx.compose.animation.core.animateFloatAsState
import eu.kanade.presentation.design.bouncyClickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.outlined.ViewStream
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import eu.kanade.presentation.components.DropdownMenu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.domain.ui.model.HistorySwipeAction
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.components.relativeDateText
import eu.kanade.presentation.entries.components.ItemCover
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import kotlin.time.Clock

private val COVER_SHAPE = DS.radiusSmall
private val ROW_SHAPE = DS.radiusCard

internal enum class HistoryTimeFilter(val label: String) {
    ALL("All"),
    TODAY("Today"),
    THIS_WEEK("This Week"),
    IN_PROGRESS("In progress"),
    COMPLETED("Completed"),
    FAVORITES("In Library"),
}

internal inline fun <T> filterHistoryByTimeRange(
    entries: List<T>,
    filter: HistoryTimeFilter,
    crossinline headerDateOrNull: (T) -> LocalDate?,
    crossinline isFavoriteItem: (T) -> Boolean = { true },
    crossinline isCompletedItem: (T) -> Boolean = { true },
): List<T> {
    if (filter == HistoryTimeFilter.ALL || entries.isEmpty()) return entries
    if (filter == HistoryTimeFilter.FAVORITES || filter == HistoryTimeFilter.IN_PROGRESS || filter == HistoryTimeFilter.COMPLETED) {
        return buildList {
            var pendingHeader: T? = null
            for (entry in entries) {
                if (headerDateOrNull(entry) != null) {
                    pendingHeader = entry
                } else {
                    val keep = when (filter) {
                        HistoryTimeFilter.FAVORITES -> isFavoriteItem(entry)
                        HistoryTimeFilter.IN_PROGRESS -> !isCompletedItem(entry)
                        HistoryTimeFilter.COMPLETED -> isCompletedItem(entry)
                        else -> false
                    }
                    if (keep) {
                        pendingHeader?.let(::add)
                        pendingHeader = null
                        add(entry)
                    }
                }
            }
        }
    }
    val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    val minEpochDay = (if (filter == HistoryTimeFilter.TODAY) today else today.minus(7, DateTimeUnit.DAY))
        .toEpochDays()
        .toLong()
    val headerEpochDays = LongArray(entries.size) { idx ->
        headerDateOrNull(entries[idx])?.toEpochDays()?.toLong() ?: Long.MIN_VALUE
    }
    val keptIndices = eu.kanade.tachiyomi.rust.RustCoreEngine.filterHistoryIndices(headerEpochDays, minEpochDay)
    return List(keptIndices.size) { i -> entries[keptIndices[i]] }
}

@Composable
internal fun historyDateLabel(date: LocalDate, relative: Boolean): String {
    if (relative) return relativeDateText(date)
    val day = date.dayOfMonth.toString().padStart(2, '0')
    val month = date.monthNumber.toString().padStart(2, '0')
    val year = (date.year % 100).toString().padStart(2, '0')
    return "$day/$month/$year"
}

private fun historySortLabel(sortMode: Int): String = when (sortMode) {
    1 -> "Oldest"
    2 -> "A–Z"
    3 -> "Z–A"
    else -> "Newest"
}

@Composable
internal fun HistoryQuickFilterBar(
    selectedFilter: HistoryTimeFilter,
    onSelectFilter: (HistoryTimeFilter) -> Unit,
    onClearAll: () -> Unit = {},
    sortMode: Int = 0,
    onCycleSortMode: () -> Unit = {},
    onSelectSortMode: (Int) -> Unit = {},
    compactMode: Boolean = false,
    onToggleCompactMode: () -> Unit = {},
    searchActive: Boolean = false,
    searchQuery: String = "",
    onSearchActiveChange: (Boolean) -> Unit = {},
    onSearchQueryChange: (String) -> Unit = {},
    sourceOptions: List<Pair<Long, String>> = emptyList(),
    selectedSourceId: Long? = null,
    onSelectSource: (Long?) -> Unit = {},
    onExportJson: () -> Unit = {},
    onExportCsv: () -> Unit = {},
    hideCompleted: Boolean = false,
    onToggleHideCompleted: () -> Unit = {},
    relativeDates: Boolean = true,
    onSetRelativeDates: (Boolean) -> Unit = {},
    groupingMode: Int = 0,
    onSelectGroupingMode: (Int) -> Unit = {},
    tapResumes: Boolean = false,
    onSetTapResumes: (Boolean) -> Unit = {},
    cleanupDays: Int = 0,
    onSetAutoCleanupDays: (Int) -> Unit = {},
    recentlyDeletedItems: List<Pair<Long, String>> = emptyList(),
    onRestoreRecentlyDeleted: (Long) -> Unit = {},
    modifier: Modifier = Modifier,
 ) {
    var showSortMenu by remember { mutableStateOf(false) }
    var showHistoryMenu by remember { mutableStateOf(false) }
    var pendingCleanupDays by remember { mutableStateOf<Int?>(null) }
    var showRecentlyDeleted by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }
    LaunchedEffect(searchActive) {
        if (searchActive) {
            searchFocusRequester.requestFocus()
        }
    }
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = DS.Spacing.lg, vertical = DS.Spacing.compact),
        horizontalArrangement = Arrangement.spacedBy(DS.Spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (searchActive) {
            item(key = "history_inline_search") {
                Row(
                    modifier = Modifier.padding(vertical = DS.Spacing.xs)
                        .background(MaterialTheme.colorScheme.surfaceContainerLow, DS.radiusSmall)
                        .padding(horizontal = DS.Spacing.md, vertical = DS.Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.Search, contentDescription = "Search history", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(DS.Size.iconSmallPlus))
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                        decorationBox = { innerTextField ->
                            Box {
                                if (searchQuery.isEmpty()) Text("Title, episode, chapter or source", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
                                innerTextField()
                            }
                        },
                        modifier = Modifier.padding(horizontal = DS.Spacing.sm).widthIn(min = 140.dp, max = 220.dp).focusRequester(searchFocusRequester),
                    )
                    IconButton(onClick = { onSearchQueryChange(""); onSearchActiveChange(false) }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close search")
                    }
                }
            }
        }
        items(HistoryTimeFilter.entries, key = { it.name }) { filter ->
            val selected = filter == selectedFilter
            Surface(
                shape = DS.radiusSmall,
                color = if (selected) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = if (selected) {
                    null
                } else {
                    BorderStroke(DS.strokeHairline, MaterialTheme.colorScheme.outlineVariant)
                },
                onClick = { onSelectFilter(filter) },
            ) {
                Text(
                    text = filter.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = DS.Spacing.md + DS.Spacing.xxs, vertical = DS.Spacing.compact),
                )
            }
        }

        // Inline sort mode switcher (Newest / Oldest / A-Z)
        item(key = "history_sort_chip") {
            Box {
                Surface(
                    shape = DS.radiusSmall,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(DS.strokeHairline, MaterialTheme.colorScheme.outlineVariant),
                    onClick = { showSortMenu = true },
                ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DS.Spacing.xs),
                    modifier = Modifier.padding(horizontal = DS.Spacing.md - DS.Spacing.xs, vertical = DS.Spacing.compact),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Sort,
                        contentDescription = "Sort",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(DS.Spacing.lg),
                    )
                    Text(
                        text = historySortLabel(sortMode),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                }
                DropdownMenu(
                    expanded = showSortMenu,
                    onDismissRequest = { showSortMenu = false },
                ) {
                    listOf("Newest first", "Oldest first", "Title A–Z", "Title Z–A").forEachIndexed { index, label ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                showSortMenu = false
                                onSelectSortMode(index)
                            },
                            trailingIcon = {
                                if (sortMode == index) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            },
                        )
                    }
                }
            }
        }

        // Compact vs Comfortable density toggle
        item(key = "history_density_toggle") {
            Surface(
                shape = DS.radiusSmall,
                color = if (compactMode) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = if (compactMode) {
                    null
                } else {
                    BorderStroke(DS.strokeHairline, MaterialTheme.colorScheme.outlineVariant)
                },
                onClick = onToggleCompactMode,
            ) {
                Icon(
                    imageVector = if (compactMode) Icons.Outlined.ViewStream else Icons.Outlined.ViewAgenda,
                    contentDescription = if (compactMode) "Compact density" else "Comfortable density",
                    tint = if (compactMode) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier
                        .padding(horizontal = DS.Spacing.md - DS.Spacing.xs, vertical = DS.Spacing.compact)
                        .size(DS.Size.iconSmallPlus),
                )
            }
        }

        item(key = "history_overflow") {
            Box {
                IconButton(onClick = { showHistoryMenu = true }) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = stringResource(MR.strings.history))
                }
                DropdownMenu(
                    expanded = showHistoryMenu,
                    onDismissRequest = { showHistoryMenu = false },
                ) {
                    DropdownMenuItem(
                        text = { Text("Search history") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        onClick = { showHistoryMenu = false; onSearchActiveChange(true) },
                    )
                    DropdownMenuItem(
                        text = { Text("Export JSON") },
                        onClick = { showHistoryMenu = false; onExportJson() },
                    )
                    DropdownMenuItem(
                        text = { Text("Export CSV") },
                        onClick = { showHistoryMenu = false; onExportCsv() },
                    )
                    DropdownMenuItem(
                        text = { Text("Recently deleted (${recentlyDeletedItems.size})") },
                        onClick = { showHistoryMenu = false; showRecentlyDeleted = true },
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Filter by source") },
                        enabled = false,
                        onClick = {},
                    )
                    DropdownMenuItem(
                        text = { Text("All sources") },
                        leadingIcon = { Checkbox(checked = selectedSourceId == null, onCheckedChange = null) },
                        onClick = { showHistoryMenu = false; onSelectSource(null) },
                    )
                    sourceOptions.forEach { (sourceId, sourceName) ->
                        DropdownMenuItem(
                            text = { Text(sourceName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            leadingIcon = { Checkbox(checked = selectedSourceId == sourceId, onCheckedChange = null) },
                            onClick = { showHistoryMenu = false; onSelectSource(sourceId) },
                        )
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Hide completed entries") },
                        leadingIcon = { Checkbox(checked = hideCompleted, onCheckedChange = null) },
                        onClick = {
                            showHistoryMenu = false
                            onToggleHideCompleted()
                        },
                    )
                    HorizontalDivider()
                    listOf("Group by day", "Group by week", "Group by month").forEachIndexed { index, label ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            leadingIcon = { Checkbox(checked = groupingMode == index, onCheckedChange = null) },
                            onClick = { showHistoryMenu = false; onSelectGroupingMode(index) },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(if (tapResumes) "Tap rows to resume" else "Tap rows to open details") },
                        leadingIcon = { Checkbox(checked = tapResumes, onCheckedChange = null) },
                        onClick = { showHistoryMenu = false; onSetTapResumes(!tapResumes) },
                    )
                    listOf(30, 60, 90).forEach { days ->
                        DropdownMenuItem(
                            text = { Text("Enable $days-day auto-cleanup") },
                            leadingIcon = { Checkbox(checked = cleanupDays == days, onCheckedChange = null) },
                            onClick = { showHistoryMenu = false; pendingCleanupDays = days },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Disable auto-cleanup") },
                        leadingIcon = { Checkbox(checked = cleanupDays == 0, onCheckedChange = null) },
                        onClick = { showHistoryMenu = false; onSetAutoCleanupDays(0) },
                    )
                    DropdownMenuItem(
                        text = { Text("Use relative dates") },
                        leadingIcon = { Checkbox(checked = relativeDates, onCheckedChange = null) },
                        onClick = {
                            showHistoryMenu = false
                            onSetRelativeDates(!relativeDates)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(MR.strings.history_favorite_only)) },
                        leadingIcon = { Icon(Icons.Outlined.FavoriteBorder, contentDescription = null) },
                        onClick = {
                            showHistoryMenu = false
                            onSelectFilter(if (selectedFilter == HistoryTimeFilter.FAVORITES) HistoryTimeFilter.ALL else HistoryTimeFilter.FAVORITES)
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(MR.strings.history_clear_all)) },
                        leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
                        onClick = {
                            showHistoryMenu = false
                            onClearAll()
                        },
                    )
                }
            }
        }
    }
    if (showRecentlyDeleted) {
        AlertDialog(
            onDismissRequest = { showRecentlyDeleted = false },
            title = { Text("Recently deleted") },
            text = {
                if (recentlyDeletedItems.isEmpty()) {
                    Text("Nothing to recover.")
                } else {
                    Column(
                        modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(DS.Spacing.xs),
                    ) {
                        recentlyDeletedItems.forEach { (historyId, label) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = label,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                TextButton(onClick = { onRestoreRecentlyDeleted(historyId) }) {
                                    Text("Restore")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showRecentlyDeleted = false }) { Text("Close") }
            },
        )
    }
    pendingCleanupDays?.let { days ->
        AlertDialog(
            onDismissRequest = { pendingCleanupDays = null },
            title = { Text("Enable automatic History cleanup?") },
            text = {
                Text("Anime and Manga History entries older than $days days will be permanently removed when their History screen opens. Downloaded files and Library entries are not deleted. This cannot be undone.")
            },
            confirmButton = {
                TextButton(onClick = {
                    onSetAutoCleanupDays(days)
                    pendingCleanupDays = null
                }) { Text("Enable") }
            },
            dismissButton = {
                TextButton(onClick = { pendingCleanupDays = null }) { Text("Cancel") }
            },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HistoryDateHeader(
    text: String,
    onClick: (() -> Unit)? = null,
    alternateText: String? = null,
    onLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var revealAlternate by remember(text) { mutableStateOf(false) }
    Text(
        text = if (revealAlternate && alternateText != null) "$text → $alternateText" else text,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(text, alternateText) {
                var dragDistance = 0f
                detectHorizontalDragGestures(
                    onHorizontalDrag = { _, amount -> dragDistance += amount },
                    onDragEnd = {
                        if (alternateText != null && dragDistance < -48f) revealAlternate = true
                        if (dragDistance > 48f) revealAlternate = false
                        dragDistance = 0f
                    },
                )
            }
            .then(
                if (onClick != null || onLongClick != null) {
                    Modifier.combinedClickable(onClick = { onClick?.invoke() }, onLongClick = onLongClick)
                } else Modifier,
            )
            .padding(horizontal = DS.Spacing.lg, vertical = DS.Spacing.sm),
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
internal fun HistoryMediaCard(
    title: String,
    coverData: Any?,
    isFavorite: Boolean,
    unitBadge: String?,
    episodeOrChapterName: String?,
    timestampText: String,
    activityCountText: String? = null,
    @Suppress("UNUSED_PARAMETER") coverBadgeText: String?,
    coverBadgeCompleted: Boolean,
    progressFraction: Float?,
    progressDetailText: String?,
    accentColor: Color,
    markActionLabel: String?,
    markActionCompleted: Boolean,
    onClickCover: () -> Unit,
    onClickResume: () -> Unit,
    tapResumes: Boolean = false,
    onClickDelete: () -> Unit,
    onClickFavorite: () -> Unit,
    onMarkToggle: (() -> Unit)?,
    onQuickRemove: (() -> Unit)? = null,
    onToggleFavorite: (() -> Unit)? = null,
    swipeRightAction: HistorySwipeAction = HistorySwipeAction.MARK_WATCHED_READ,
    swipeLeftAction: HistorySwipeAction = HistorySwipeAction.REMOVE_FROM_HISTORY,
    selected: Boolean = false,
    selectionMode: Boolean = false,
    onLongPress: (() -> Unit)? = null,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var showSheet by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val dismissState = rememberSwipeToDismissBoxState(
        positionalThreshold = { distance -> distance * 0.38f },
    )

    val canSwipeRight = !selectionMode && canPerformSwipeAction(swipeRightAction, onMarkToggle)
    val canSwipeLeft = !selectionMode && canPerformSwipeAction(swipeLeftAction, onMarkToggle)

    fun performSwipeAction(action: HistorySwipeAction) {
        when (action) {
            HistorySwipeAction.DISABLED -> {}
            HistorySwipeAction.MARK_WATCHED_READ -> onMarkToggle?.invoke()
            HistorySwipeAction.REMOVE_FROM_HISTORY -> (onQuickRemove ?: onClickDelete).invoke()
            HistorySwipeAction.TOGGLE_LIBRARY -> (onToggleFavorite ?: onClickFavorite).invoke()
            HistorySwipeAction.OPEN_INFO -> onClickCover()
        }
    }

    LaunchedEffect(dismissState.currentValue) {
        when (dismissState.currentValue) {
            SwipeToDismissBoxValue.StartToEnd -> {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                performSwipeAction(swipeRightAction)
                dismissState.snapTo(SwipeToDismissBoxValue.Settled)
            }
            SwipeToDismissBoxValue.EndToStart -> {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                performSwipeAction(swipeLeftAction)
                dismissState.snapTo(SwipeToDismissBoxValue.Settled)
            }
            SwipeToDismissBoxValue.Settled -> {}
        }
    }

    val rowBackground = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
    val statusDetail = progressDetailText ?: if (coverBadgeCompleted) "Completed" else null
    val metaLine = listOfNotNull(
        timestampText.takeIf { it.isNotBlank() },
        statusDetail?.takeIf { it.isNotBlank() },
        activityCountText?.takeIf { it.isNotBlank() },
    ).joinToString(" • ")

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = DS.Spacing.md, vertical = DS.Spacing.xxs),
    ) {
        SwipeToDismissBox(
            state = dismissState,
            enableDismissFromStartToEnd = canSwipeRight,
            enableDismissFromEndToStart = canSwipeLeft,
            backgroundContent = {
                val revealProgress by animateFloatAsState(
                    targetValue = dismissState.progress.coerceIn(0f, 1f),
                    label = "historySwipeReveal",
                )
                val direction = dismissState.dismissDirection
                val action = when (direction) {
                    SwipeToDismissBoxValue.StartToEnd -> swipeRightAction
                    SwipeToDismissBoxValue.EndToStart -> swipeLeftAction
                    SwipeToDismissBoxValue.Settled -> HistorySwipeAction.DISABLED
                }
                val isStartToEnd = direction == SwipeToDismissBoxValue.StartToEnd
                val swipeVisual = swipeActionVisual(
                    action = action,
                    accentColor = accentColor,
                    markActionLabel = markActionLabel,
                    markActionCompleted = markActionCompleted,
                    isFavorite = isFavorite,
                )
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(ROW_SHAPE)
                        .background(swipeVisual.backgroundColor)
                        .padding(horizontal = DS.Spacing.xl),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (isStartToEnd) Arrangement.Start else Arrangement.End,
                ) {
                    if (swipeVisual.icon != null && swipeVisual.label != null) {
                        if (isStartToEnd) {
                            Icon(
                                imageVector = swipeVisual.icon,
                                contentDescription = swipeVisual.label,
                                tint = swipeVisual.contentColor,
                                modifier = Modifier.graphicsLayer {
                                    alpha = revealProgress
                                    scaleX = 0.86f + (0.14f * revealProgress)
                                    scaleY = 0.86f + (0.14f * revealProgress)
                                },
                            )
                            Spacer(modifier = Modifier.width(DS.Spacing.sm))
                            Text(
                                text = swipeVisual.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = swipeVisual.contentColor,
                            )
                        } else {
                            Text(
                                text = swipeVisual.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = swipeVisual.contentColor,
                            )
                            Spacer(modifier = Modifier.width(DS.Spacing.sm))
                            Icon(
                                imageVector = swipeVisual.icon,
                                contentDescription = swipeVisual.label,
                                tint = swipeVisual.contentColor,
                                modifier = Modifier.graphicsLayer {
                                    alpha = revealProgress
                                    scaleX = 0.86f + (0.14f * revealProgress)
                                    scaleY = 0.86f + (0.14f * revealProgress)
                                },
                            )
                        }
                    }
                }
            },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (selected) Modifier.background(rowBackground, ROW_SHAPE) else Modifier)
                    .semantics {
                        customActions = buildList {
                            add(CustomAccessibilityAction("Open details") { onClickCover(); true })
                            add(CustomAccessibilityAction("Resume") { onClickResume(); true })
                            onToggleFavorite?.let { action ->
                                add(CustomAccessibilityAction("Toggle Library membership") { action(); true })
                            }
                            onMarkToggle?.let { action ->
                                add(CustomAccessibilityAction(markActionLabel ?: "Mark watched or read") { action(); true })
                            }
                            onQuickRemove?.let { action ->
                                add(CustomAccessibilityAction("Remove from history") { action(); true })
                            }
                        }
                    }
                    .combinedClickable(
                        onClick = {
                            if (selectionMode) {
                                onLongPress?.invoke()
                            } else {
                                if (tapResumes) onClickResume() else onClickCover()
                            }
                        },
                        onLongClick = {
                            if (onLongPress != null) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onLongPress()
                            } else {
                                showSheet = true
                            }
                        },
                    )
                    .padding(horizontal = DS.Spacing.sm, vertical = DS.Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(if (compact) DS.Size.touchTarget else DS.Size.historyCoverSize)
                        .height(if (compact) DS.Size.historyCoverSize else DS.Size.historyCardHeight)
                        .clip(COVER_SHAPE),
                ) {
                    ItemCover.Book(
                        modifier = Modifier.fillMaxSize(),
                        data = coverData,
                        onClick = {
                            if (selectionMode) {
                                onLongPress?.invoke()
                            } else {
                                onClickCover()
                            }
                        },
                    )
                    if (progressFraction != null && progressFraction > 0f) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(Color.Black.copy(alpha = 0.58f)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                                    .fillMaxHeight()
                                    .background(accentColor),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(if (compact) DS.Spacing.sm else DS.Spacing.md))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(if (compact) DS.Spacing.historyMetadataCompactGap else DS.Spacing.historyMetadataGap),
                ) {
                    // Line 1: Title (SemiBold)
                    Text(
                        text = title,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = if (compact) DS.TypeScale.bodyMedium else DS.TypeScale.bodyMedium,
                            lineHeight = if (compact) DS.TypeScale.titleSmall else DS.TypeScale.titleMedium,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    // Line 2: Tonal unit pill + episode/chapter name
                    if (unitBadge != null || !episodeOrChapterName.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(DS.Spacing.compact),
                        ) {
                            if (unitBadge != null) {
                                Surface(
                                    shape = DS.radiusPill,
                                    color = accentColor.copy(alpha = 0.13f),
                                ) {
                                    Text(
                                        text = unitBadge,
                                        color = accentColor,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = DS.Spacing.sm, vertical = DS.Spacing.tight),
                                    )
                                }
                            }
                            if (!episodeOrChapterName.isNullOrBlank()) {
                                Text(
                                    text = episodeOrChapterName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                            }
                        }
                    }

                    // Line 3: Relative time + status / remaining time in muted text
                    if (metaLine.isNotBlank()) {
                        Text(
                            text = metaLine,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Spacer(modifier = Modifier.width(DS.Spacing.md + DS.Spacing.xxs))

                // Keep the selection affordance; row actions are exposed through swipe gestures.
                if (selectionMode) {
                    Icon(
                        imageVector = if (selected) {
                            Icons.Outlined.CheckCircle
                        } else {
                            Icons.Outlined.RadioButtonUnchecked
                        },
                        contentDescription = null,
                        tint = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        },
                        modifier = Modifier
                            .padding(end = DS.Spacing.compact)
                            .size(DS.Size.historyActionIconSize),
                    )
                }
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(start = if (compact) DS.Size.historyCoverSize else DS.Size.historyDividerStart, end = DS.Spacing.sm),
            thickness = DS.strokeHairline,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
        )
    }

    if (showSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSheet = false },
            sheetState = sheetState,
            shape = DS.radiusSheetTop,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = DS.Spacing.xl)
                    .padding(bottom = DS.Spacing.navigationItemStandardExpandedHorizontal),
                verticalArrangement = Arrangement.spacedBy(DS.Spacing.xs),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(DS.Spacing.md + DS.Spacing.xs),
                    modifier = Modifier.padding(bottom = DS.Spacing.md),
                ) {
                    Box(
                        modifier = Modifier
                            .width(DS.Size.touchTarget)
                            .height(DS.Size.historyCoverSize)
                            .clip(COVER_SHAPE),
                    ) {
                        ItemCover.Book(
                            modifier = Modifier.fillMaxSize(),
                            data = coverData,
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(DS.Spacing.xs),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val sub = listOfNotNull(unitBadge, episodeOrChapterName).joinToString(" • ")
                        if (sub.isNotBlank()) {
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                HorizontalDivider(
                    thickness = DS.strokeHairline,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                )
                Spacer(modifier = Modifier.height(DS.Spacing.xs))

                HistorySheetActionRow(
                    icon = Icons.Outlined.PlayArrow,
                    label = "Resume",
                    tint = accentColor,
                    onClick = {
                        showSheet = false
                        onClickResume()
                    },
                )
                HistorySheetActionRow(
                    icon = Icons.Outlined.Info,
                    label = stringResource(MR.strings.action_show_manga),
                    onClick = {
                        showSheet = false
                        onClickCover()
                    },
                )
                if (onMarkToggle != null && markActionLabel != null) {
                    HistorySheetActionRow(
                        icon = if (markActionCompleted) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        label = markActionLabel,
                        onClick = {
                            showSheet = false
                            onMarkToggle()
                        },
                    )
                }
                HistorySheetActionRow(
                    icon = Icons.Outlined.DeleteOutline,
                    label = stringResource(MR.strings.action_delete),
                    tint = MaterialTheme.colorScheme.error,
                    onClick = {
                        showSheet = false
                        onClickDelete()
                    },
                )
            }
        }
    }
}

@Composable
private fun HistorySheetActionRow(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(DS.radiusMedium)
            .bouncyClickable(onClick = onClick)
            .padding(horizontal = DS.Spacing.md, vertical = DS.Spacing.md + DS.Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DS.Spacing.md + DS.Spacing.xs),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(DS.Size.historyActionIconSize),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = tint,
        )
    }
}

private data class SwipeActionVisual(
    val icon: ImageVector?,
    val label: String?,
    val backgroundColor: Color,
    val contentColor: Color,
)

private fun canPerformSwipeAction(
    action: HistorySwipeAction,
    onMarkToggle: (() -> Unit)?,
): Boolean = when (action) {
    HistorySwipeAction.DISABLED -> false
    HistorySwipeAction.MARK_WATCHED_READ -> onMarkToggle != null
    HistorySwipeAction.REMOVE_FROM_HISTORY,
    HistorySwipeAction.TOGGLE_LIBRARY,
    HistorySwipeAction.OPEN_INFO,
    -> true
}

@Composable
private fun swipeActionVisual(
    action: HistorySwipeAction,
    accentColor: Color,
    markActionLabel: String?,
    markActionCompleted: Boolean,
    isFavorite: Boolean,
): SwipeActionVisual = when (action) {
    HistorySwipeAction.DISABLED -> SwipeActionVisual(
        icon = null,
        label = null,
        backgroundColor = Color.Transparent,
        contentColor = Color.Transparent,
    )
    HistorySwipeAction.MARK_WATCHED_READ -> SwipeActionVisual(
        icon = if (markActionCompleted) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
        label = markActionLabel ?: "Mark watched / read",
        backgroundColor = accentColor.copy(alpha = 0.18f),
        contentColor = accentColor,
    )
    HistorySwipeAction.REMOVE_FROM_HISTORY -> SwipeActionVisual(
        icon = Icons.Outlined.DeleteOutline,
        label = "Remove",
        backgroundColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
    )
    HistorySwipeAction.TOGGLE_LIBRARY -> SwipeActionVisual(
        icon = if (isFavorite) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
        label = if (isFavorite) "Remove from library" else "Add to library",
        backgroundColor = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    )
    HistorySwipeAction.OPEN_INFO -> SwipeActionVisual(
        icon = Icons.Outlined.Info,
        label = "Open info",
        backgroundColor = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
    )
}
