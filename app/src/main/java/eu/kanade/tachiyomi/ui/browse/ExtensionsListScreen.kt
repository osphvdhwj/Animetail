package eu.kanade.tachiyomi.ui.browse

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.components.TabbedScreen
import eu.kanade.tachiyomi.ui.browse.anime.extension.AnimeExtensionsViewModel
import eu.kanade.tachiyomi.ui.browse.anime.extension.animeExtensionsTab
import eu.kanade.tachiyomi.ui.browse.manga.extension.MangaExtensionsViewModel
import eu.kanade.tachiyomi.ui.browse.manga.extension.mangaExtensionsTab
import tachiyomi.i18n.MR

@Composable
fun ExtensionsListScreen(isAnime: Boolean) {
    if (isAnime) {
        AnimeExtensionsListScreen()
    } else {
        MangaExtensionsListScreen()
    }
}

@Composable
private fun AnimeExtensionsListScreen() {
    val viewModel = metroViewModel<AnimeExtensionsViewModel>()
    val searchQuery = viewModel.searchQuery.collectAsStateWithLifecycle().value

    TabbedScreen(
        titleRes = MR.strings.label_extensions,
        tabs = listOf(animeExtensionsTab(viewModel)),
        animeSearchQuery = searchQuery,
        onChangeAnimeSearchQuery = viewModel::search,
        animeExtensionsTabIndex = 0,
        showTabRow = false,
    )
}

@Composable
private fun MangaExtensionsListScreen() {
    val viewModel = metroViewModel<MangaExtensionsViewModel>()
    val searchQuery = viewModel.searchQuery.collectAsStateWithLifecycle().value

    TabbedScreen(
        titleRes = MR.strings.label_extensions,
        tabs = listOf(mangaExtensionsTab(viewModel)),
        mangaSearchQuery = searchQuery,
        onChangeMangaSearchQuery = viewModel::search,
        mangaExtensionsTabIndex = 0,
        showTabRow = false,
    )
}
