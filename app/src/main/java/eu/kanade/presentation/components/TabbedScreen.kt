package eu.kanade.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import eu.kanade.tachiyomi.ui.browse.feed.FeedScreenModel
import kotlinx.coroutines.launch
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.design.LocalNavigationBarOverlayClearance
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun TabbedScreen(
    titleRes: StringResource?,
    tabs: List<TabContent>,
    modifier: Modifier = Modifier,
    state: PagerState = rememberPagerState { tabs.size },
    mangaSearchQuery: String? = null,
    onChangeMangaSearchQuery: (String?) -> Unit = {},
    animeSearchQuery: String? = null,
    onChangeAnimeSearchQuery: (String?) -> Unit = {},
    animeExtensionsTabIndex: Int = -1,
    mangaExtensionsTabIndex: Int = -1,
    // KMK -->
    feedScreenModel: FeedScreenModel? = null,
    // KMK <--
    titleContent: (@Composable (TabContent) -> Unit)? = null,
    showTabRow: Boolean = true,
    titleSurface: Boolean = true,
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    Scaffold(
        topBar = {
            if (titleRes != null) {
                val currentPage = state.currentPage.coerceIn(0, tabs.lastIndex)
                val tab = tabs[currentPage]
                val searchEnabled = tab.searchEnabled

                val actualQuery = when (currentPage) {
                    mangaExtensionsTabIndex -> mangaSearchQuery
                    animeExtensionsTabIndex -> animeSearchQuery
                    else -> null
                }

                val actualOnChange = when (currentPage) {
                    mangaExtensionsTabIndex -> onChangeMangaSearchQuery
                    animeExtensionsTabIndex -> onChangeAnimeSearchQuery
                    else -> ({})
                }

                SearchToolbar(
                    titleContent = {
                        if (titleContent != null) {
                            titleContent(tab)
                        } else {
                            AppBarTitle(
                                stringResource(titleRes),
                                modifier = modifier,
                                null,
                                tab.numberTitle,
                            )
                        }
                    },
                    searchEnabled = searchEnabled,
                    searchQuery = if (searchEnabled) actualQuery else null,
                    onChangeSearchQuery = actualOnChange,
                    actions = { AppBarActions(tab.actions) },
                    navigateUp = tab.navigateUp,
                    titleSurface = titleSurface,
                )
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { contentPadding ->
        val topInset = contentPadding.calculateTopPadding()
        var tabRowHeightPx by remember { mutableIntStateOf(0) }
        val tabRowHeight = with(LocalDensity.current) { tabRowHeightPx.toDp() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = contentPadding.calculateStartPadding(LocalLayoutDirection.current),
                    end = contentPadding.calculateEndPadding(LocalLayoutDirection.current),
                ),
        ) {
            HorizontalPager(
                modifier = Modifier.fillMaxSize(),
                state = state,
                verticalAlignment = Alignment.Top,
            ) { page ->
                // Forward the clearance as padding; do not add it again in nested scaffolds.
                val pagePadding = PaddingValues(
                    top = topInset + if (showTabRow) tabRowHeight else 0.dp,
                    bottom = contentPadding.calculateBottomPadding(),
                )
                CompositionLocalProvider(LocalNavigationBarOverlayClearance provides 0.dp) {
                    tabs[page].content(pagePadding, snackbarHostState)
                }
            }

            if (showTabRow) {
                PillTabRow(
                    tabs = tabs.map { tab ->
                        PillTab(
                            label = stringResource(tab.titleRes),
                            badgeCount = tab.badgeNumber,
                        )
                    },
                    selectedIndex = state.currentPage.coerceIn(0, tabs.lastIndex),
                    onSelect = { index -> scope.launch { state.animateScrollToPage(index) } },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = topInset)
                        .onSizeChanged { tabRowHeightPx = it.height },
                )
            }
        }
    }
}

data class TabContent(
    val titleRes: StringResource,
    val badgeNumber: Int? = null,
    val searchEnabled: Boolean = false,
    val actions: List<AppBar.AppBarAction> = listOf(),
    val content: @Composable (contentPadding: PaddingValues, snackbarHostState: SnackbarHostState) -> Unit,
    val numberTitle: Int = 0,
    val cancelAction: () -> Unit = {},
    val navigateUp: (() -> Unit)? = null,
)
