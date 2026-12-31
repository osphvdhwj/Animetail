package eu.kanade.tachiyomi.ui.history

import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.navigator.tab.LocalTabNavigator
import cafe.adriel.voyager.navigator.tab.TabOptions
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.core.preference.asState
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.domain.ui.model.NavStyle
import eu.kanade.presentation.components.LibraryMediaSwitcher
import eu.kanade.presentation.history.LocalHistoryRowSwipe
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
import tachiyomi.presentation.core.i18n.stringResource
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

data object HistoriesTab : eu.kanade.presentation.util.Tab {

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

    @Composable
    override fun isEnabled(): Boolean {
        val scope = rememberCoroutineScope()
        return remember {
            Injekt.get<UiPreferences>().showNavHistory.asState(scope)
        }.value
    }

    @Composable
    override fun Content() {
        val context = LocalContext.current
        val fromMore = currentNavigationStyle() == NavStyle.MOVE_HISTORY_TO_MORE
        val mangaHistoryViewModel = metroViewModel<MangaHistoryViewModel>()
        val mangaHistoryState by mangaHistoryViewModel.state.collectAsStateWithLifecycle()
        val mangaSearchQuery = mangaHistoryState.searchQuery
        val animeHistoryViewModel = metroViewModel<AnimeHistoryViewModel>()
        val animeHistoryState by animeHistoryViewModel.state.collectAsStateWithLifecycle()
        val animeSearchQuery = animeHistoryState.searchQuery

        var rowSwiping by remember { mutableStateOf(false) }
        val onRowSwipe = remember { { swiping: Boolean -> rowSwiping = swiping } }
        val pagerState = androidx.compose.foundation.pager.rememberPagerState { 2 }
        val scope = rememberCoroutineScope()
        val animeHistoryCount = animeHistoryState.list?.let { content ->
            content.days.sumOf { day -> day.rows.sumOf { it.entries.size } }
        }
        val mangaHistoryCount = mangaHistoryState.list?.let { content ->
            content.days.sumOf { day -> day.rows.sumOf { it.entries.size } }
        }

        CompositionLocalProvider(
            LocalHistoryRowSwipe provides onRowSwipe,
        ) {
            eu.kanade.presentation.components.TabbedScreen(
                titleRes = MR.strings.history,
                tabs = persistentListOf(
                    animeHistoryTab(context, fromMore),
                    mangaHistoryTab(context, fromMore),
                ),
                state = pagerState,
                mangaSearchQuery = mangaSearchQuery,
                onChangeMangaSearchQuery = mangaHistoryViewModel::updateSearchQuery,
                animeSearchQuery = animeSearchQuery,
                onChangeAnimeSearchQuery = animeHistoryViewModel::search,
                animeExtensionsTabIndex = 0,
                mangaExtensionsTabIndex = 1,
                titleContent = { _ ->
                    LibraryMediaSwitcher(
                        isAnime = pagerState.currentPage == 0,
                        onSelectAnime = { scope.launch { pagerState.animateScrollToPage(0) } },
                        onSelectManga = { scope.launch { pagerState.animateScrollToPage(1) } },
                        animeCount = animeHistoryCount,
                        mangaCount = mangaHistoryCount,
                    )
                },
                titleSurface = false,
                // The top media switcher already switches Anime/Manga History; no duplicate tab row.
                showTabRow = false,
            )
        }

        LaunchedEffect(Unit) {
            (context as? MainActivity)?.ready = true
        }
    }
}
