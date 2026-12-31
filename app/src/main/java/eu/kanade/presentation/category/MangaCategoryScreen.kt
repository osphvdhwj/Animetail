package eu.kanade.presentation.category

import eu.kanade.presentation.design.DS

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import tachiyomi.presentation.core.components.AppIconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.category.components.CategoryFloatingActionButton
import eu.kanade.presentation.category.components.CategoryListItem
import eu.kanade.tachiyomi.ui.category.manga.MangaCategoryScreenState
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import tachiyomi.domain.category.model.Category
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.util.plus

@Composable
fun MangaCategoryScreen(
    state: MangaCategoryScreenState.Success,
    settingsContent: @Composable () -> Unit = {},
    onClickCreate: () -> Unit,
    onClickRename: (Category) -> Unit,
    onClickHide: (Category) -> Unit,
    onClickDelete: (Category) -> Unit,
    onChangeOrder: (Category, Int) -> Unit,
    selectedIds: Set<Long>,
    onToggleSelection: (Category) -> Unit,
    onLongPressSelection: (Category) -> Unit,
    onClearSelection: () -> Unit,
    onSelectAll: () -> Unit,
    onBulkDelete: () -> Unit,
    onPreloadDefaults: (() -> Unit)? = null,
    @Suppress("UNUSED_PARAMETER") onAddPreset: ((String) -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(),
) {
    val lazyListState = rememberLazyListState()
    Scaffold(
        floatingActionButton = {
            CategoryFloatingActionButton(
                lazyListState = lazyListState,
                onCreate = onClickCreate,
                onPreloadDefaults = onPreloadDefaults,
            )
        },
        contentWindowInsets = WindowInsets(0),
    ) { innerPadding ->
        val combinedPadding = innerPadding + contentPadding
        if (state.isEmpty) {
            EmptyScreen(
                stringRes = MR.strings.information_empty_category,
                modifier = Modifier.padding(combinedPadding),
            )
            return@Scaffold
        }

        CategoryContent(
            categories = state.categories,
            lazyListState = lazyListState,
            paddingValues = combinedPadding,
            settingsContent = settingsContent,
            onClickRename = onClickRename,
            onClickHide = onClickHide,
            onClickDelete = onClickDelete,
            onChangeOrder = onChangeOrder,
            selectedIds = selectedIds,
            onToggleSelection = onToggleSelection,
            onLongPressSelection = onLongPressSelection,
            onClearSelection = onClearSelection,
            onSelectAll = onSelectAll,
            onBulkDelete = onBulkDelete,
        )
    }
}

@Composable
private fun CategoryContent(
    categories: List<Category>,
    lazyListState: LazyListState,
    paddingValues: PaddingValues,
    settingsContent: @Composable () -> Unit,
    onClickRename: (Category) -> Unit,
    onClickHide: (Category) -> Unit,
    onClickDelete: (Category) -> Unit,
    onChangeOrder: (Category, Int) -> Unit,
    selectedIds: Set<Long>,
    onToggleSelection: (Category) -> Unit,
    onLongPressSelection: (Category) -> Unit,
    onClearSelection: () -> Unit,
    onSelectAll: () -> Unit,
    onBulkDelete: () -> Unit,
) {
    val categoriesState = remember { categories.toMutableStateList() }
    val reorderableState = rememberReorderableLazyListState(lazyListState) { from, to ->
        val fromIndex = from.index
        val toIndex = to.index
        if (fromIndex in 1 until categoriesState.size && toIndex in 1 until categoriesState.size) {
            val item = categoriesState.removeAt(fromIndex)
            val safeToIndex = toIndex.coerceIn(1, categoriesState.size)
            categoriesState.add(safeToIndex, item)
            onChangeOrder(item, safeToIndex)
        }
    }

    LaunchedEffect(categories) {
        if (!reorderableState.isAnyItemDragging) {
            categoriesState.clear()
            categoriesState.addAll(categories)
        }
    }

    androidx.compose.foundation.layout.Column(
        modifier = Modifier
            .fillMaxSize()
            // Apply the top bar inset once to the whole column so the list does not add a
            // second, empty band between the settings switches and the first category row.
            .padding(top = paddingValues.calculateTopPadding()),
    ) {
    settingsContent()
    if (selectedIds.isNotEmpty()) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = DS.Spacing.sm), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            AppIconButton(onClick = onClearSelection) { Icon(Icons.Outlined.Close, contentDescription = "Clear selection") }
            Text(stringResource(MR.strings.selected_count, selectedIds.size), modifier = Modifier.weight(1f))
            TextButton(onClick = onSelectAll) { Text(stringResource(if (selectedIds == categoriesState.drop(1).filter { it.id != 0L }.map { it.id }.toSet()) MR.strings.action_deselect_all else MR.strings.action_select_all)) }
            TextButton(onClick = onBulkDelete) { Text(stringResource(MR.strings.action_delete)) }
            TextButton(enabled = selectedIds.size == 1, onClick = { categoriesState.firstOrNull { it.id in selectedIds }?.let(onClickRename) }) { Text(stringResource(MR.strings.action_rename_category)) }
        }
    }
    // Name the unit of the switcher count so a number is not read as entries or episodes.
    Text(
        text = pluralStringResource(TLMR.plurals.category_count, categoriesState.size, categoriesState.size),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = DS.Spacing.md, vertical = DS.Spacing.xs),
    )
    LazyColumn(
        modifier = Modifier.weight(1f),
        state = lazyListState,
        contentPadding = PaddingValues(
            start = DS.Spacing.md,
            end = DS.Spacing.md,
            top = DS.Spacing.sm,
            // Keep the last category row clear of the "+ Add" FAB and the gesture bar.
            bottom = maxOf(paddingValues.calculateBottomPadding(), 96.dp),
        ),
        verticalArrangement = Arrangement.spacedBy(DS.Spacing.sm),
    ) {
        items(
            items = categoriesState,
            key = { category -> category.key },
            contentType = { "category_item" },
        ) { category ->
            val pinned = category.id == 0L || categoriesState.firstOrNull()?.id == category.id
            ReorderableItem(reorderableState, category.key) {
                CategoryListItem(
                    modifier = Modifier.animateItem(),
                    category = category,
                    onRename = { onClickRename(category) },
                    onHide = { onClickHide(category) },
                    onDelete = { onClickDelete(category) },
                    onClick = { if (!pinned && selectedIds.isNotEmpty()) onToggleSelection(category) else if (selectedIds.isEmpty()) onClickRename(category) },
                    onLongClick = { if (!pinned && selectedIds.isEmpty()) onLongPressSelection(category) },
                    selected = category.id in selectedIds,
                    draggable = !pinned,
                    protected = pinned,
                )
            }
        }
    }
    }
}

private val Category.key inline get() = "category-$id"
