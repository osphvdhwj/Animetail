package eu.kanade.presentation.category

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import eu.kanade.presentation.category.components.CategoryFloatingActionButton
import eu.kanade.presentation.category.components.CategoryListItem
import eu.kanade.tachiyomi.ui.category.manga.MangaCategoryScreenState
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import tachiyomi.domain.category.model.Category
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.screens.EmptyScreen

import eu.kanade.presentation.category.components.CategoryHeaderCard
import eu.kanade.presentation.category.components.EmptyCategoryCard

@Composable
fun MangaCategoryScreen(
    state: MangaCategoryScreenState.Success,
    onClickCreate: () -> Unit,
    onClickRename: (Category) -> Unit,
    onClickHide: (Category) -> Unit,
    onClickDelete: (Category) -> Unit,
    onChangeOrder: (Category, Int) -> Unit,
    onPreloadDefaults: (() -> Unit)? = null,
    onAddPreset: ((String) -> Unit)? = null,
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
    ) { paddingValues ->
        if (state.isEmpty) {
            EmptyCategoryCard(
                onCreateClick = onClickCreate,
                modifier = Modifier.padding(paddingValues),
                onPreloadDefaults = onPreloadDefaults,
            )
            return@Scaffold
        }

        CategoryContent(
            categories = state.categories,
            lazyListState = lazyListState,
            paddingValues = paddingValues,
            onClickRename = onClickRename,
            onClickHide = onClickHide,
            onClickDelete = onClickDelete,
            onChangeOrder = onChangeOrder,
            onAddPreset = onAddPreset,
        )
    }
}

@Composable
private fun CategoryContent(
    categories: List<Category>,
    lazyListState: LazyListState,
    paddingValues: PaddingValues,
    onClickRename: (Category) -> Unit,
    onClickHide: (Category) -> Unit,
    onClickDelete: (Category) -> Unit,
    onChangeOrder: (Category, Int) -> Unit,
    onAddPreset: ((String) -> Unit)? = null,
) {
    val categoriesState = remember { categories.toMutableStateList() }
    val reorderableState = rememberReorderableLazyListState(lazyListState) { from, to ->
        val fromIndex = from.index
        val toIndex = to.index
        if (fromIndex in categoriesState.indices) {
            val item = categoriesState.removeAt(fromIndex)
            val safeToIndex = toIndex.coerceIn(0, categoriesState.size)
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

    val activeCount = remember(categories) { categories.count { !it.hidden } }
    val hiddenCount = remember(categories) { categories.count { it.hidden } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues),
    ) {
        CategoryHeaderCard(
            totalCount = categories.size,
            activeCount = activeCount,
            hiddenCount = hiddenCount,
            isAnime = false,
            existingCategories = categoriesState.map { it.name },
            onAddPreset = onAddPreset,
            modifier = Modifier.padding(
                start = MaterialTheme.padding.medium,
                end = MaterialTheme.padding.medium,
                top = MaterialTheme.padding.small,
                bottom = MaterialTheme.padding.small,
            ),
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = lazyListState,
            contentPadding = PaddingValues(
                start = MaterialTheme.padding.medium,
                end = MaterialTheme.padding.medium,
                bottom = MaterialTheme.padding.medium,
            ),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
        ) {
            items(
                items = categoriesState,
                key = { category -> category.key },
                contentType = { "category_item" },
            ) { category ->
                ReorderableItem(reorderableState, category.key) {
                    CategoryListItem(
                        modifier = Modifier.animateItem(),
                        category = category,
                        onRename = { onClickRename(category) },
                        onHide = { onClickHide(category) },
                        onDelete = { onClickDelete(category) },
                    )
                }
            }
        }
    }
}

private val Category.key inline get() = "category-$id"
