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
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.navigator.tab.LocalTabNavigator
import cafe.adriel.voyager.navigator.tab.TabOptions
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
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.stringResource

data object CategoriesTab : Tab {

    override val options: TabOptions
        @Composable
        get() {
            val isSelected = LocalTabNavigator.current.current.key == key
            val image = AnimatedImageVector.animatedVectorResource(R.drawable.anim_updates_enter)
            return TabOptions(
                index = 7u,
                title = stringResource(AYMR.strings.general_categories),
                icon = rememberAnimatedVectorPainter(image, isSelected),
            )
        }

    private val switchToMangaCategoryTabChannel = Channel<Unit>(1, BufferOverflow.DROP_OLDEST)

    fun showMangaCategory() {
        switchToMangaCategoryTabChannel.trySend(Unit)
    }

    @Composable
    override fun Content() {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()

        val categoryScreenModel = rememberScreenModel { CategoryScreenModel() }
        val animeCategoryScreenModel = categoryScreenModel.anime
        val mangaCategoryScreenModel = categoryScreenModel.manga
        // KMK -->
        val feedScreenModel = rememberScreenModel { FeedScreenModel() }
        // KMK <--

        val animeState by animeCategoryScreenModel.state.collectAsStateWithLifecycle()
        val mangaState by mangaCategoryScreenModel.state.collectAsStateWithLifecycle()

        val tabs = persistentListOf(
            animeCategoryTab(animeCategoryScreenModel),
            mangaCategoryTab(mangaCategoryScreenModel),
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
            titleSurface = false,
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
            launch {
                animeCategoryScreenModel.events.collectLatest { event ->
                    if (event is AnimeCategoryEvent.LocalizedMessage) {
                        context.toast(event.stringRes)
                    }
                }
            }
        }
    }
}
