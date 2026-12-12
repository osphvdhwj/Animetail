package eu.kanade.tachiyomi.ui.browse

import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cafe.adriel.voyager.core.model.rememberScreenModel
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.navigator.tab.LocalTabNavigator
import cafe.adriel.voyager.navigator.tab.TabOptions
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.core.preference.asState
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.presentation.components.TabbedScreen
import eu.kanade.presentation.library.components.LibraryMediaSwitcher
import eu.kanade.presentation.util.Tab
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.connections.discord.DiscordRPCService
import eu.kanade.tachiyomi.data.connections.discord.DiscordScreen
import eu.kanade.tachiyomi.ui.browse.anime.extension.AnimeExtensionsViewModel
import eu.kanade.tachiyomi.ui.browse.anime.extension.animeExtensionsTab
import eu.kanade.tachiyomi.ui.browse.anime.migration.sources.migrateAnimeSourceTab
import eu.kanade.tachiyomi.ui.browse.anime.source.animeSourcesTab
import eu.kanade.tachiyomi.ui.browse.anime.source.globalsearch.GlobalAnimeSearchScreen
import eu.kanade.tachiyomi.ui.browse.feed.FeedScreenModel
import eu.kanade.tachiyomi.ui.browse.feed.feedTab
import eu.kanade.tachiyomi.ui.browse.manga.extension.MangaExtensionsViewModel
import eu.kanade.tachiyomi.ui.browse.manga.extension.mangaExtensionsTab
import eu.kanade.tachiyomi.ui.browse.manga.migration.sources.migrateMangaSourceTab
import eu.kanade.tachiyomi.ui.browse.manga.source.mangaSourcesTab
import eu.kanade.tachiyomi.ui.browse.manga.source.globalsearch.GlobalMangaSearchScreen
import eu.kanade.tachiyomi.ui.main.MainActivity
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow
import mihon.app.di.appGraph
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

data object BrowseTab : Tab {
    private fun readResolve(): Any = BrowseTab

    private var activeMediaIsAnime: Boolean = true

    override val options: TabOptions
        @Composable
        get() {
            val isSelected = LocalTabNavigator.current.current.key == key
            val image = AnimatedImageVector.animatedVectorResource(R.drawable.anim_browse_enter)
            return TabOptions(
                index = 3u,
                title = stringResource(MR.strings.browse),
                icon = rememberAnimatedVectorPainter(image, isSelected),
            )
        }

    override suspend fun onReselect(navigator: Navigator) {
        if (activeMediaIsAnime) {
            navigator.push(GlobalAnimeSearchScreen())
        } else {
            navigator.push(GlobalMangaSearchScreen())
        }
    }

    // SY -->
    @Composable
    override fun isEnabled(): Boolean {
        val scope = rememberCoroutineScope()
        return remember {
            Injekt.get<UiPreferences>().showNavBrowse.asState(scope)
        }.value
    }
    // SY <--

    private enum class PortalTabTarget {
        ANIME_EXTENSIONS,
        MANGA_EXTENSIONS,
        FEED,
        WEB_PORTALS,
        MIGRATE,
    }

    private val switchToPortalTabChannel = Channel<PortalTabTarget>(1, BufferOverflow.DROP_OLDEST)

    fun showExtension() {
        switchToPortalTabChannel.trySend(PortalTabTarget.MANGA_EXTENSIONS)
    }

    fun showAnimeExtension() {
        switchToPortalTabChannel.trySend(PortalTabTarget.ANIME_EXTENSIONS)
    }

    fun showFeed() {
        switchToPortalTabChannel.trySend(PortalTabTarget.FEED)
    }

    fun showWebPortals() {
        switchToPortalTabChannel.trySend(PortalTabTarget.WEB_PORTALS)
    }

    fun showMigrate() {
        switchToPortalTabChannel.trySend(PortalTabTarget.MIGRATE)
    }

    @Composable
    override fun Content() {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        // SY -->
        val uiPreferences = remember { context.appGraph.uiPreferences }
        val hideFeedTab by remember { uiPreferences.hideFeedTab.asState(scope) }
        val feedTabInFront by remember { uiPreferences.feedTabInFront.asState(scope) }
        // SY <--

        var isAnime by rememberSaveable { mutableStateOf(true) }
        LaunchedEffect(isAnime) {
            activeMediaIsAnime = isAnime
        }

        // Hoisted for extensions tab's search bar
        val mangaExtensionsViewModel = metroViewModel<MangaExtensionsViewModel>()
        val mangaExtensionsSearchQuery by mangaExtensionsViewModel.searchQuery.collectAsStateWithLifecycle()
        val mangaBrowseNotifications by mangaExtensionsViewModel.updatesCount.collectAsStateWithLifecycle()

        val animeExtensionsViewModel = metroViewModel<AnimeExtensionsViewModel>()
        val animeExtensionsSearchQuery by animeExtensionsViewModel.searchQuery.collectAsStateWithLifecycle()
        val animeBrowseNotifications by animeExtensionsViewModel.updatesCount.collectAsStateWithLifecycle()

        val animeExtensionsTabContent = animeExtensionsTab(animeExtensionsViewModel)
        val mangaExtensionsTabContent = mangaExtensionsTab(mangaExtensionsViewModel)

        // KMK -->
        val feedScreenModel = rememberScreenModel { FeedScreenModel() }
        // KMK <--

        val feedTabContent = feedTab(
            screenModel = feedScreenModel,
            isAnime = isAnime,
        )
        val sourcesTabContent = if (isAnime) animeSourcesTab() else mangaSourcesTab()
        val extensionsTabContent = if (isAnime) animeExtensionsTabContent else mangaExtensionsTabContent
        val migrateTabContent = if (isAnime) migrateAnimeSourceTab() else migrateMangaSourceTab()

        val tabs = when {
            hideFeedTab ->
                listOf(
                    sourcesTabContent,
                    extensionsTabContent,
                    migrateTabContent,
                )

            feedTabInFront ->
                listOf(
                    feedTabContent,
                    sourcesTabContent,
                    extensionsTabContent,
                    migrateTabContent,
                )

            else ->
                listOf(
                    sourcesTabContent,
                    extensionsTabContent,
                    feedTabContent,
                    migrateTabContent,
                )
        }

        val animeExtensionsTabIndex = if (isAnime) tabs.indexOf(extensionsTabContent) else -1
        val mangaExtensionsTabIndex = if (!isAnime) tabs.indexOf(extensionsTabContent) else -1
        val feedTabIndex = tabs.indexOf(feedTabContent)
        val migrateTabIndex = tabs.indexOf(migrateTabContent)

        val state = rememberPagerState { tabs.size }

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
            titleContent = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LibraryMediaSwitcher(
                        isAnime = isAnime,
                        onSelectAnime = { isAnime = true },
                        onSelectManga = { isAnime = false },
                    )
                    val browseNotificationCount = if (isAnime) animeBrowseNotifications else mangaBrowseNotifications
                    IconButton(
                        onClick = {
                            if (isAnime) showAnimeExtension() else showExtension()
                        },
                    ) {
                        BadgedBox(
                            badge = {
                                if (browseNotificationCount > 0) {
                                    Badge {
                                        androidx.compose.material3.Text(
                                            text = if (browseNotificationCount > 99) "99+" else browseNotificationCount.toString(),
                                        )
                                    }
                                }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = "Browse notifications",
                            )
                        }
                    }
                }
            },
        )
        LaunchedEffect(
            tabs,
            feedTabIndex,
            migrateTabIndex,
        ) {
            switchToPortalTabChannel.receiveAsFlow()
                .collectLatest { target ->
                    when (target) {
                        PortalTabTarget.ANIME_EXTENSIONS -> {
                            isAnime = true
                            val idx = tabs.indexOf(animeExtensionsTabContent)
                            if (idx >= 0) state.scrollToPage(idx)
                        }
                        PortalTabTarget.MANGA_EXTENSIONS -> {
                            isAnime = false
                            val idx = tabs.indexOf(mangaExtensionsTabContent)
                            if (idx >= 0) state.scrollToPage(idx)
                        }
                        PortalTabTarget.FEED -> {
                            if (feedTabIndex >= 0) state.scrollToPage(feedTabIndex)
                        }
                        PortalTabTarget.WEB_PORTALS -> {
                            // Web portals removed from Browse; focus Sources tab
                            state.scrollToPage(0)
                        }
                        PortalTabTarget.MIGRATE -> {
                            if (migrateTabIndex >= 0) state.scrollToPage(migrateTabIndex)
                        }
                    }
                }
        }

        LaunchedEffect(Unit) {
            (context as? MainActivity)?.ready = true
            // AM (DISCORD) -->
            DiscordRPCService.setScreen(context, DiscordScreen.BROWSE)
            // <-- AM (DISCORD)
        }
    }
}
