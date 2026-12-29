package eu.kanade.tachiyomi.ui.history

import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.FlipToBack
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.navigator.tab.LocalTabNavigator
import cafe.adriel.voyager.navigator.tab.TabOptions
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.core.preference.asState
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.domain.ui.model.NavStyle
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.presentation.components.SearchToolbar
import eu.kanade.presentation.history.anime.AnimeHistoryUiModel
import eu.kanade.presentation.history.manga.MangaHistoryUiModel
import eu.kanade.presentation.library.components.LibraryMediaSwitcher
import eu.kanade.presentation.util.Tab
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.history.anime.AnimeHistoryViewModel
import eu.kanade.tachiyomi.ui.history.anime.animeHistoryTab
import eu.kanade.tachiyomi.ui.history.anime.resumeLastEpisodeSeenEvent
import eu.kanade.tachiyomi.ui.history.manga.MangaHistoryViewModel
import eu.kanade.tachiyomi.ui.history.manga.mangaHistoryTab
import eu.kanade.tachiyomi.ui.main.MainActivity
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

/**
 * Combined History tab displaying chronological viewing and reading logs
 * for Anime and Manga with search, filtering, and unified M3E glass switcher pill.
 */
data object HistoriesTab : Tab {

    override val options: TabOptions
        @Composable
        get() {
            val isSelected = LocalTabNavigator.current.current.key == key
            val image = AnimatedImageVector.animatedVectorResource(R.drawable.anim_history_enter)
            val index: UShort = when (currentNavigationStyle()) {
                NavStyle.MOVE_HISTORY_TO_MORE -> 5u
                NavStyle.MOVE_BROWSE_TO_MORE -> 3u
                else -> 2u
            }
            return TabOptions(
                index = index,
                title = stringResource(MR.strings.history),
                icon = rememberAnimatedVectorPainter(image, isSelected),
            )
        }

    override suspend fun onReselect(navigator: Navigator) {
        resumeLastEpisodeSeenEvent.send(Unit)
    }

    // SY -->
    @Composable
    override fun isEnabled(): Boolean {
        val scope = rememberCoroutineScope()
        return remember {
            Injekt.get<UiPreferences>().showNavHistory.asState(scope)
        }.value
    }
    // SY <--

    @Composable
    override fun Content() {
        val context = LocalContext.current
        val fromMore = currentNavigationStyle() == NavStyle.MOVE_HISTORY_TO_MORE
        val scope = rememberCoroutineScope()
        val snackbarHostState = remember { SnackbarHostState() }

        // Hoisted for history tab's search bar & view models
        val mangaHistoryViewModel = metroViewModel<MangaHistoryViewModel>()
        val mangaHistoryState by mangaHistoryViewModel.state.collectAsStateWithLifecycle()
        val mangaSearchQuery = mangaHistoryState.searchQuery
        val animeHistoryViewModel = metroViewModel<AnimeHistoryViewModel>()
        val animeHistoryState by animeHistoryViewModel.state.collectAsStateWithLifecycle()
        val animeSearchQuery = animeHistoryState.searchQuery

        val animeTab = animeHistoryTab(context, fromMore, snackbarHostState)
        val mangaTab = mangaHistoryTab(context, fromMore, snackbarHostState)

        val pagerState = rememberPagerState { 2 }
        val isAnime = pagerState.currentPage == 0
        val currentTab = if (isAnime) animeTab else mangaTab

        val animeCount = animeHistoryState.list?.count { it is AnimeHistoryUiModel.Item }
        val mangaCount = mangaHistoryState.list?.count { it is MangaHistoryUiModel.Item }
        val activeQuery = if (isAnime) animeSearchQuery else mangaSearchQuery
        val isSelectionMode = if (isAnime) animeHistoryState.selectionMode else mangaHistoryState.selectionMode
        val selectedCount = if (isAnime) animeHistoryState.selectedIds.size else mangaHistoryState.selectedIds.size

        Scaffold(
            topBar = {
                if (isSelectionMode) {
                    AppBar(
                        title = null,
                        actionModeCounter = selectedCount,
                        onCancelActionMode = {
                            if (isAnime) {
                                animeHistoryViewModel.clearSelection()
                            } else {
                                mangaHistoryViewModel.clearSelection()
                            }
                        },
                        actionModeActions = {
                            AppBarActions(
                                persistentListOf(
                                    AppBar.Action(
                                        title = stringResource(MR.strings.action_select_all),
                                        icon = Icons.Outlined.SelectAll,
                                        onClick = {
                                            if (isAnime) {
                                                animeHistoryViewModel.toggleAllSelection()
                                            } else {
                                                mangaHistoryViewModel.toggleAllSelection()
                                            }
                                        },
                                    ),
                                    AppBar.Action(
                                        title = stringResource(MR.strings.action_select_inverse),
                                        icon = Icons.Outlined.FlipToBack,
                                        onClick = {
                                            if (isAnime) {
                                                animeHistoryViewModel.invertSelection()
                                            } else {
                                                mangaHistoryViewModel.invertSelection()
                                            }
                                        },
                                    ),
                                    AppBar.Action(
                                        title = if (isAnime) "Mark watched / unwatched" else "Mark read / unread",
                                        icon = Icons.Outlined.DoneAll,
                                        onClick = {
                                            if (isAnime) {
                                                animeHistoryViewModel.markSelectedSeen()
                                            } else {
                                                mangaHistoryViewModel.markSelectedRead()
                                            }
                                        },
                                    ),
                                    AppBar.Action(
                                        title = stringResource(MR.strings.action_delete),
                                        icon = Icons.Outlined.DeleteOutline,
                                        onClick = {
                                            if (isAnime) {
                                                animeHistoryViewModel.removeSelectedFromHistory()
                                            } else {
                                                mangaHistoryViewModel.removeSelectedFromHistory()
                                            }
                                        },
                                    ),
                                ),
                            )
                        },
                    )
                } else {
                    SearchToolbar(
                        titleContent = {
                            LibraryMediaSwitcher(
                                isAnime = isAnime,
                                onSelectAnime = {
                                    scope.launch { pagerState.animateScrollToPage(TAB_ANIME) }
                                },
                                onSelectManga = {
                                    scope.launch { pagerState.animateScrollToPage(TAB_MANGA) }
                                },
                                animeCount = animeCount,
                                mangaCount = mangaCount,
                            )
                        },
                        searchEnabled = true,
                        searchQuery = activeQuery,
                        onChangeSearchQuery = { query ->
                            if (isAnime) {
                                animeHistoryViewModel.search(query)
                            } else {
                                mangaHistoryViewModel.updateSearchQuery(query)
                            }
                        },
                        actions = { AppBarActions(currentTab.actions) },
                        navigateUp = currentTab.navigateUp,
                        titleSurface = false,
                    )
                }
            },
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        ) { contentPadding ->
            Box(
                modifier = Modifier.fillMaxSize(),
            ) {
                HorizontalPager(
                    modifier = Modifier.fillMaxSize(),
                    state = pagerState,
                    flingBehavior = PagerDefaults.flingBehavior(
                        state = pagerState,
                        snapAnimationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    ),
                    verticalAlignment = Alignment.Top,
                ) { page ->
                    val tab = if (page == TAB_ANIME) animeTab else mangaTab
                    tab.content(
                        androidx.compose.foundation.layout.PaddingValues(
                            top = contentPadding.calculateTopPadding(),
                            bottom = contentPadding.calculateBottomPadding(),
                        ),
                        snackbarHostState,
                    )
                }
            }
        }

        LaunchedEffect(Unit) {
            (context as? MainActivity)?.ready = true
        }
    }
}

private const val TAB_ANIME = 0
private const val TAB_MANGA = 1
