package eu.kanade.tachiyomi.ui.category

import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.platform.LocalContext
import androidx.navigation3.runtime.result.ResultEffect
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.components.TabbedScreen
import eu.kanade.presentation.components.SegmentedPillOption
import eu.kanade.presentation.components.SegmentedPillSwitcher
import eu.kanade.presentation.util.Tab
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.browse.feed.FeedScreenModel
import eu.kanade.tachiyomi.ui.category.anime.AnimeCategoryEvent
import eu.kanade.tachiyomi.ui.category.anime.AnimeCategoryScreenModel
import eu.kanade.tachiyomi.ui.category.anime.AnimeCategoryScreenState
import eu.kanade.tachiyomi.ui.category.anime.animeCategoryTab
import eu.kanade.tachiyomi.ui.category.manga.MangaCategoryEvent
import eu.kanade.tachiyomi.ui.category.manga.MangaCategoryScreenModel
import eu.kanade.tachiyomi.ui.category.manga.MangaCategoryScreenState
import eu.kanade.tachiyomi.ui.category.manga.mangaCategoryTab
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.util.system.toast
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import tachiyomi.i18n.aniyomi.AYMR

data object CategoriesShowMangaEvent

@Composable
fun CategoriesTab() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val animeCategoryScreenModel = metroViewModel<AnimeCategoryScreenModel>()
    val mangaCategoryScreenModel = metroViewModel<MangaCategoryScreenModel>()
    // KMK -->
    val feedScreenModel = metroViewModel<FeedScreenModel>()
    // KMK <--

    val tabs = persistentListOf(
        animeCategoryTab(),
        mangaCategoryTab(),
    )

    val state = rememberPagerState { tabs.size }

    TabbedScreen(
        titleRes = AYMR.strings.general_categories,
        tabs = tabs,
        state = state,
        // KMK -->
        feedScreenModel = feedScreenModel,
        // KMK <--
    )

    ResultEffect<CategoriesShowMangaEvent> {
        scope.launch { state.scrollToPage(1) }
    }

    @Composable
    override fun Content() {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()

        val animeCategoryScreenModel = rememberScreenModel { AnimeCategoryScreenModel() }
        val mangaCategoryScreenModel = rememberScreenModel { MangaCategoryScreenModel() }
        // KMK -->
        val feedScreenModel = rememberScreenModel { FeedScreenModel() }
        // KMK <--

        val animeState by animeCategoryScreenModel.state.collectAsStateWithLifecycle()
        val mangaState by mangaCategoryScreenModel.state.collectAsStateWithLifecycle()

        val tabs = persistentListOf(
            animeCategoryTab(),
            mangaCategoryTab(),
        )

        val state = rememberPagerState { tabs.size }

        TabbedScreen(
            titleRes = AYMR.strings.general_categories,
            tabs = tabs,
            state = state,
            // KMK -->
            feedScreenModel = feedScreenModel,
            // KMK <--
            showTabRow = false,
            titleContent = {
                SegmentedPillSwitcher(
                    selectedIndex = state.currentPage.coerceIn(0, 1),
                    options = listOf(
                        SegmentedPillOption(
                            label = "Anime",
                            icon = Icons.Outlined.Movie,
                            count = (animeState as? AnimeCategoryScreenState.Success)?.categories?.size,
                        ),
                        SegmentedPillOption(
                            label = "Manga",
                            icon = Icons.Outlined.MenuBook,
                            count = (mangaState as? MangaCategoryScreenState.Success)?.categories?.size,
                        ),
                    ),
                    onSelect = { page -> scope.launch { state.animateScrollToPage(page) } },
                )
            },
        )
        LaunchedEffect(Unit) {
            switchToMangaCategoryTabChannel.receiveAsFlow()
                .collectLatest { state.scrollToPage(1) }
        }

        LaunchedEffect(Unit) {
            (context as? MainActivity)?.ready = true
        }

        LaunchedEffect(Unit) {
            launch {
                mangaCategoryScreenModel.events.collectLatest { event ->
                    if (event is MangaCategoryEvent.LocalizedMessage) {
                        context.toast(event.stringRes)
                    }
                }
            }
        }
        launch {
            animeCategoryScreenModel.events.collectLatest { event ->
                if (event is AnimeCategoryEvent.LocalizedMessage) {
                    context.toast(event.stringRes)
                }
            }
        }
    }
}
