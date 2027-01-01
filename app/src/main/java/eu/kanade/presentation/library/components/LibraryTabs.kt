package eu.kanade.presentation.library.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import eu.kanade.presentation.category.visualName
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.components.PillTab
import eu.kanade.presentation.components.PillTabRow
import tachiyomi.domain.category.model.Category

@Composable
internal fun LibraryTabs(
    categories: List<Category>,
    pagerState: PagerState,
    getNumberOfItemsForCategory: (Category) -> Int?,
    onTabItemClick: (Int) -> Unit,
) {
    val currentPageIndex = pagerState.currentPage.coerceAtMost(categories.lastIndex)
    PillTabRow(
        tabs = categories.map { category ->
            PillTab(
                label = category.visualName,
                badgeCount = getNumberOfItemsForCategory(category),
            )
        },
        selectedIndex = currentPageIndex,
        onSelect = onTabItemClick,
        contentPadding = PaddingValues(
            start = DS.Spacing.screenHorizontal,
            end = DS.Spacing.screenHorizontal,
            top = DS.Spacing.none,
            bottom = DS.Spacing.xxs,
        ),
        compact = true,
    )
}
