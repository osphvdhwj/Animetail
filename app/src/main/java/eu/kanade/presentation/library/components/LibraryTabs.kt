package eu.kanade.presentation.library.components

import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.category.visualName
import eu.kanade.presentation.design.bouncyPress
import kotlinx.coroutines.launch
import tachiyomi.domain.category.model.Category
import tachiyomi.presentation.core.components.material.TabText

@Composable
internal fun LibraryTabs(
    categories: List<Category>,
    pagerState: PagerState,
    getNumberOfItemsForCategory: (Category) -> Int?,
    onTabItemClick: (Int) -> Unit,
    onReorderCategory: (Int, Int) -> Unit,
    canReorderCategories: Boolean,
) {
    if (categories.isEmpty()) return

    val tabs = remember(categories) { categories.toMutableStateList() }
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val edgeSize = with(LocalDensity.current) { 48.dp.toPx() }
    val tabWidths = remember { mutableStateMapOf<Long, Int>() }
    val tabOffsets = remember { mutableStateMapOf<Long, Float>() }
    var rowLeft by remember { mutableFloatStateOf(0f) }
    var rowWidth by remember { mutableFloatStateOf(0f) }
    var draggingIndex by remember { mutableIntStateOf(-1) }
    var dragAccum by remember { mutableFloatStateOf(0f) }
    var currentCategoryId by remember { mutableStateOf<Long?>(null) }

    val draggedCategory = tabs.getOrNull(draggingIndex)
    val draggedCenter = draggedCategory?.let { category ->
        tabOffsets[category.id]?.plus((tabWidths[category.id] ?: 0) / 2f)?.plus(dragAccum)
    }
    val nearLeftEdge = draggingIndex > 1 && draggedCenter != null && draggedCenter - rowLeft < edgeSize
    val nearRightEdge = draggingIndex in 1 until tabs.lastIndex && draggedCenter != null && rowLeft + rowWidth - draggedCenter < edgeSize

    LaunchedEffect(draggingIndex, nearLeftEdge, nearRightEdge) {
        if (draggingIndex < 1) return@LaunchedEffect
        val delta = when {
            nearLeftEdge -> -20f
            nearRightEdge -> 20f
            else -> return@LaunchedEffect
        }
        while (true) {
            if (scrollState.animateScrollBy(delta, animationSpec = tween(50)) == 0f) break
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
            .onGloballyPositioned {
                rowLeft = it.positionInRoot().x
                rowWidth = it.size.width.toFloat()
            },
    ) {
        tabs.forEachIndexed { index, category ->
            key(category.id) {
            val interactionSource = remember(category.id) { MutableInteractionSource() }
            val isSelected = pagerState.currentPage.coerceIn(0, tabs.lastIndex) == index
            val currentIndex = rememberUpdatedState(index)
            Box(
                modifier = Modifier
                    .onGloballyPositioned {
                        tabWidths[category.id] = it.size.width
                        tabOffsets[category.id] = it.positionInRoot().x
                    }
                    .then(
                        if (index == 0 || !canReorderCategories) {
                            Modifier
                        } else {
                            Modifier.pointerInput(category.id) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        draggingIndex = currentIndex.value
                                        dragAccum = 0f
                                        currentCategoryId = tabs.getOrNull(pagerState.currentPage)?.id
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        if (draggingIndex < 1) return@detectDragGesturesAfterLongPress
                                        dragAccum += dragAmount.x
                                        val target = computeTarget(
                                            fromIndex = draggingIndex,
                                            dragAmount = dragAccum,
                                            tabs = tabs,
                                            tabWidths = tabWidths,
                                        )
                                        if (target != draggingIndex && target in 1..tabs.lastIndex) {
                                            val from = draggingIndex
                                            val moved = tabs.removeAt(from)
                                            tabs.add(target, moved)
                                            onReorderCategory(from, target)
                                            draggingIndex = target
                                            dragAccum = 0f
                                            val newPage = currentCategoryId?.let { id ->
                                                tabs.indexOfFirst { it.id == id }
                                            } ?: -1
                                            if (newPage >= 0) {
                                                scope.launch { pagerState.scrollToPage(newPage) }
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        draggingIndex = -1
                                        dragAccum = 0f
                                        currentCategoryId = null
                                    },
                                    onDragCancel = {
                                        draggingIndex = -1
                                        dragAccum = 0f
                                        currentCategoryId = null
                                    },
                                )
                            }
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Tab(
                    modifier = Modifier
                        .bouncyPress(interactionSource = interactionSource)
                        .semantics { selected = isSelected },
                    interactionSource = interactionSource,
                    selected = isSelected,
                    onClick = { onTabItemClick(index) },
                    text = {
                        TabText(
                            text = category.visualName,
                            badgeCount = getNumberOfItemsForCategory(category),
                        )
                    },
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .width(24.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                            .background(MaterialTheme.colorScheme.primary),
                    )
                }
            }
            }
        }
    }
    HorizontalDivider()
}

private fun computeTarget(
    fromIndex: Int,
    dragAmount: Float,
    tabs: List<Category>,
    tabWidths: Map<Long, Int>,
): Int {
    var target = fromIndex
    var remaining = dragAmount
    if (remaining > 0f) {
        while (target < tabs.lastIndex) {
            val nextWidth = tabWidths[tabs[target + 1].id]?.toFloat() ?: break
            val threshold = nextWidth / 2f
            if (remaining <= threshold) break
            remaining -= threshold
            target++
        }
    } else if (remaining < 0f) {
        while (target > 1) {
            val previousWidth = tabWidths[tabs[target - 1].id]?.toFloat() ?: break
            val threshold = previousWidth / 2f
            if (-remaining <= threshold) break
            remaining += threshold
            target--
        }
    }
    return target.coerceIn(1, tabs.lastIndex)
}
