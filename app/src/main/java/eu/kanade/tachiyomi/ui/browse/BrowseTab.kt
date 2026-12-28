package eu.kanade.tachiyomi.ui.browse

import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.result.ResultEffect
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.core.preference.asState
import eu.kanade.presentation.components.TabbedScreen
import eu.kanade.tachiyomi.ui.browse.anime.extension.AnimeExtensionsViewModel
import eu.kanade.tachiyomi.ui.browse.anime.extension.animeExtensionsTab
import eu.kanade.tachiyomi.ui.browse.anime.migration.sources.migrateAnimeSourceTab
import eu.kanade.tachiyomi.ui.browse.anime.source.animeSourcesTab
import eu.kanade.tachiyomi.ui.browse.feed.FeedScreenModel
import eu.kanade.tachiyomi.ui.browse.feed.feedTab
import eu.kanade.tachiyomi.ui.browse.manga.extension.MangaExtensionsViewModel
import eu.kanade.tachiyomi.ui.browse.manga.extension.mangaExtensionsTab
import eu.kanade.tachiyomi.ui.browse.manga.migration.sources.migrateMangaSourceTab
import eu.kanade.tachiyomi.ui.browse.manga.source.mangaSourcesTab
import eu.kanade.tachiyomi.ui.home.TopLevelRoute
import eu.kanade.tachiyomi.ui.main.MainActivity
import kotlinx.coroutines.launch
import mihon.app.di.appGraph
import mihon.core.navigation.GlobalAnimeSearchRoute
import mihon.core.navigation.LocalNavigator
import tachiyomi.i18n.MR

data class BrowseShowExtensionsEvent(val isAnime: Boolean)

@Composable
fun BrowseTab() {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // SY -->
    val uiPreferences = remember { context.appGraph.uiPreferences }
    val hideFeedTab by remember { uiPreferences.hideFeedTab.asState(scope) }
    val feedTabInFront by remember { uiPreferences.feedTabInFront.asState(scope) }
    // SY <--

    // Hoisted for extensions tab's search bar
    val mangaExtensionsViewModel = metroViewModel<MangaExtensionsViewModel>()
    val mangaExtensionsSearchQuery by mangaExtensionsViewModel.searchQuery.collectAsStateWithLifecycle()

    val animeExtensionsViewModel = metroViewModel<AnimeExtensionsViewModel>()
    val animeExtensionsSearchQuery by animeExtensionsViewModel.searchQuery.collectAsStateWithLifecycle()

    val animeExtensionsTabContent = animeExtensionsTab(animeExtensionsViewModel)
    val mangaExtensionsTabContent = mangaExtensionsTab(mangaExtensionsViewModel)

    // KMK -->
    val feedScreenModel = metroViewModel<FeedScreenModel>()
    // KMK <--

    // The source tabs can jump directly to the matching extension tab.
    // These indices are stable for the two supported tab layouts.
    val animeExtensionsTabIndex = if (hideFeedTab) 2 else 3
    val mangaExtensionsTabIndex = if (hideFeedTab) 3 else 4
    val state = rememberPagerState { if (hideFeedTab) 6 else 7 }

    val animeSourcesTabContent = animeSourcesTab(
        onExtensionsClick = {
            scope.launch { state.animateScrollToPage(animeExtensionsTabIndex) }
        },
    )
    val mangaSourcesTabContent = mangaSourcesTab(
        onExtensionsClick = {
            scope.launch { state.animateScrollToPage(mangaExtensionsTabIndex) }
        },
    )

    val tabs = when {
        hideFeedTab ->
            listOf(
                animeSourcesTabContent,
                mangaSourcesTabContent,
                animeExtensionsTabContent,
                mangaExtensionsTabContent,
                migrateAnimeSourceTab(),
                migrateMangaSourceTab(),
            )

        feedTabInFront ->
            listOf(
                feedTab(
                    feedScreenModel,
                ),
                animeSourcesTabContent,
                mangaSourcesTabContent,
                animeExtensionsTabContent,
                mangaExtensionsTabContent,
                migrateAnimeSourceTab(),
                migrateMangaSourceTab(),
            )

        else ->
            listOf(
                animeSourcesTabContent,
                mangaSourcesTabContent,
                feedTab(
                    feedScreenModel,
                ),
                animeExtensionsTabContent,
                mangaExtensionsTabContent,
                migrateAnimeSourceTab(),
                migrateMangaSourceTab(),
            )
    }

    TabbedScreen(
        titleRes = MR.strings.browse,
        tabs = tabs,
        state = state,
        mangaSearchQuery = mangaExtensionsSearchQuery,
        onChangeMangaSearchQuery = mangaExtensionsViewModel::search,
        animeSearchQuery = animeExtensionsSearchQuery,
        onChangeAnimeSearchQuery = animeExtensionsViewModel::search,
        animeExtensionsTabIndex = animeExtensionsTabIndex,
        mangaExtensionsTabIndex = mangaExtensionsTabIndex,
        // KMK -->
        feedScreenModel = feedScreenModel,
        // KMK <--
        scrollable = true,
    )

    ResultEffect<BrowseShowExtensionsEvent> { event ->
        val tabIndex = if (event.isAnime) animeExtensionsTabIndex else mangaExtensionsTabIndex
        if (tabIndex >= 0) {
            scope.launch { state.scrollToPage(tabIndex) }
        }
    }

    ResultEffect<Unit>(resultKey = TopLevelRoute.Browse.reselectEventKey) {
        navigator.push(GlobalAnimeSearchRoute())
    }

    LaunchedEffect(Unit) {
        (context as? MainActivity)?.ready = true
    }
}
