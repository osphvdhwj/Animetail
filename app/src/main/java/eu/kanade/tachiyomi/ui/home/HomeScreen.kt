package eu.kanade.tachiyomi.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItem as M3NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRailItem as M3NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import cafe.adriel.voyager.navigator.tab.LocalTabNavigator
import cafe.adriel.voyager.navigator.tab.TabNavigator
import eu.kanade.core.preference.asState
import eu.kanade.domain.ui.model.NavBarStyle
import eu.kanade.domain.ui.model.StartScreen
import eu.kanade.presentation.components.FloatingIslandNavItem
import eu.kanade.presentation.components.FloatingIslandNavigationBar
import eu.kanade.presentation.components.navPillItemWeight
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.util.Screen
import eu.kanade.presentation.util.isTabletUi
import eu.kanade.tachiyomi.ui.browse.BrowseTab
import eu.kanade.tachiyomi.ui.browse.anime.source.globalsearch.GlobalAnimeSearchScreen
import eu.kanade.tachiyomi.ui.download.DownloadsTab
import eu.kanade.tachiyomi.ui.entries.anime.AnimeScreen
import eu.kanade.tachiyomi.ui.entries.manga.MangaScreen
import eu.kanade.tachiyomi.ui.discover.TrackingTab
import eu.kanade.tachiyomi.ui.history.HistoriesTab
import eu.kanade.tachiyomi.ui.library.LibraryTab
import eu.kanade.tachiyomi.ui.library.anime.AnimeLibraryTab
import eu.kanade.tachiyomi.ui.library.manga.MangaLibrarySearchEvent
import eu.kanade.tachiyomi.ui.library.manga.MangaLibraryTab
import eu.kanade.tachiyomi.ui.more.MoreTab
import eu.kanade.tachiyomi.ui.player.CastManager
import eu.kanade.tachiyomi.ui.player.cast.CastBackend
import eu.kanade.tachiyomi.ui.player.cast.CastControls
import eu.kanade.tachiyomi.ui.player.cast.CastMiniController
import eu.kanade.tachiyomi.ui.player.cast.components.ConnectedCast
import eu.kanade.tachiyomi.ui.player.cast.components.rememberConnectedCast
import eu.kanade.tachiyomi.ui.player.cast.dlna.DlnaMiniController
import eu.kanade.tachiyomi.ui.updates.UpdatesTab
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import mihon.core.navigation.AnimeRoute
import mihon.core.navigation.DownloadQueueRoute
import mihon.core.navigation.LocalNavigator
import mihon.core.navigation.MangaRoute
import mihon.core.navigation.Navigator
import mihon.core.navigation.NavigatorDisplay
import mihon.core.navigation.rememberNavigator
import mihon.presentation.core.util.isTabletUi
import soup.compose.material.motion.animation.materialFadeThroughIn
import soup.compose.material.motion.animation.materialFadeThroughOut
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

@Serializable
sealed interface TopLevelRoute : NavKey {

    val reselectEventKey: String
        get() = "TabReselectEvent:$this"

    @Composable
    override fun Content() {
        val context = LocalContext.current
        val uiPreferences = context.appGraph.uiPreferences
        val navStyle by uiPreferences.navStyle.collectAsState()
        val navigator = LocalNavigator.currentOrThrow
        // SY -->
        val scope = rememberCoroutineScope()
        val alwaysShowLabel by remember {
            uiPreferences.bottomBarLabels.asState(scope)
        }
        // SY <--
        val activity = context as? ComponentActivity
        val preferences = context.appGraph.preferenceStore
        val isCastEnabled = remember { context.appGraph.playerPreferences.enableCast().get() }
        val castManager = remember(activity, isCastEnabled) {
            if (isCastEnabled) activity?.let { CastManager(it, preferences) } else null
        }

        LaunchedEffect(castManager) {
            castManager?.startDeviceDiscovery()
            castManager?.reconnect()
        }

        val showHomeTab by uiPreferences.showHomeTab.collectAsState()
        val navBarStyle by uiPreferences.navBarStyle.collectAsState()
        val navPillDensity by uiPreferences.navPillDensity.collectAsState()
        val startScreenPref by uiPreferences.startScreen.collectAsState()
        val lastUsedTabName = remember { uiPreferences.lastUsedTabName.get() }

        val enabledTabs = navStyle.tabs.filter { it.isEnabled() }
        val effectiveStartTab = remember(showHomeTab, startScreenPref, enabledTabs, lastUsedTabName) {
            val fallbackTab = if (showHomeTab) HomeTab else LibraryTab
            if (startScreenPref == StartScreen.LAST_USED) {
                enabledTabs.firstOrNull { it::class.simpleName == lastUsedTabName }
                    ?: fallbackTab
            } else {
                val configuredTab = startScreenPref.tab
                if ((configuredTab == HomeTab && !showHomeTab) || !navStyle.tabs.contains(configuredTab)) {
                    fallbackTab
                } else {
                    configuredTab
                }
            }
        }
        Scaffold(
            bottomBar = {
                if (!tabletUi) {
                    Column {
                        val isConnected =
                            castManager.castState.collectAsState().value == CastManager.CastState.CONNECTED
                        val dlnaConnected = rememberConnectedCast() == ConnectedCast.DLNA
                        val castControls by remember { appGraph.playerPreferences.castControls() }.collectAsState()
                        AnimatedVisibility(
                            visible = (isConnected || dlnaConnected) && castControls == CastControls.MINI_PLAYER,
                            enter = expandVertically(),
                            exit = shrinkVertically(),
                        ) {
                            val miniPlayerModifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                            if (dlnaConnected) {
                                DlnaMiniController(miniPlayerModifier)
                            } else {
                                CastMiniController(castManager = castManager, modifier = miniPlayerModifier)
                            }
                        }

        TabNavigator(
            tab = effectiveStartTab,
            key = TAB_NAVIGATOR_KEY,
        ) { tabNavigator ->
            LaunchedEffect(tabNavigator.current) {
                val name = tabNavigator.current::class.simpleName ?: return@LaunchedEffect
                if (navStyle.tabs.any { it::class.simpleName == name }) {
                    uiPreferences.lastUsedTabName.set(name)
                }
            }

            // Provide usable navigator to content screen
            CompositionLocalProvider(LocalNavigator provides navigator) {
                val bottomNavVisible by produceState(initialValue = true) {
                    showBottomNavEvent.receiveAsFlow().collectLatest { value = it }
                }

                Scaffold(
                    containerColor = Color.Transparent,
                    startBar = {
                        if (isTabletUi()) {
                            NavigationRail {
                                navStyle.tabs
                                    .filter { it.isEnabled() }
                                    .forEach {
                                        NavigationRailItem(it, alwaysShowLabel)
                                    }
                            }
                        }
                    }
                }
            },
            contentWindowInsets = WindowInsets(0),
        ) { contentPadding ->
            Box(
                modifier = Modifier
                    .padding(contentPadding)
                    .consumeWindowInsets(contentPadding),
            ) {
                val tabStateHolder = rememberSaveableStateHolder()
                NavigatorDisplay(
                    navigator = tabNavigator,
                    entryDecorators = listOf(
                        remember(tabStateHolder) {
                            NavEntryDecorator { entry ->
                                tabStateHolder.SaveableStateProvider(entry.contentKey) { entry.Content() }
                            }
                        },
                    ),
                    transitionSpec = { spec },
                    popTransitionSpec = { spec },
                    predictivePopTransitionSpec = { spec },
                    entryProvider = entryProvider {
                        entry<TopLevelRoute.Home> {
                            HomeTab()
                        }
                        entry<TopLevelRoute.AnimeLibrary> {
                            AnimeLibraryTab()
                        }
                        entry<TopLevelRoute.MangaLibrary> {
                            MangaLibraryTab()
                        }
                        entry<TopLevelRoute.Updates> {
                            UpdatesTab()
                        }
                        entry<TopLevelRoute.History> {
                            HistoriesTab()
                        }
                        entry<TopLevelRoute.Browse> {
                            BrowseTab()
                        }
                        entry<TopLevelRoute.More> {
                            MoreTab()
                        }
                    },
                    bottomBar = {
                        if (!isTabletUi()) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                if (castManager != null) {
                                    val isConnected =
                                        castManager.castState.collectAsState().value == CastManager.CastState.CONNECTED
                                    AnimatedVisibility(
                                        visible = isConnected,
                                        enter = expandVertically(
                                            expandFrom = Alignment.Bottom,
                                            animationSpec = DS.Motion.fold(),
                                        ) + fadeIn(animationSpec = DS.Motion.fast()),
                                        exit = shrinkVertically(
                                            shrinkTowards = Alignment.Bottom,
                                            animationSpec = DS.Motion.fold(),
                                        ) + fadeOut(animationSpec = DS.Motion.fast()),
                                    ) {
                                        CastMiniController(
                                            castManager = castManager,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = DS.Spacing.screenHorizontal, vertical = 4.dp),
                                        )
                                    }
                                }

                                AnimatedVisibility(
                                    visible = bottomNavVisible,
                                    enter = expandVertically(expandFrom = Alignment.Bottom),
                                    exit = shrinkVertically(shrinkTowards = Alignment.Bottom),
                                ) {
                                    val visibleTabs = navStyle.tabs.filter { it.isEnabled() }
                                    if (navBarStyle == NavBarStyle.FLOATING_PILL) {
                                        val tabNavigator = LocalTabNavigator.current
                                        val selectedIndex = visibleTabs.indexOfFirst {
                                            it::class == tabNavigator.current::class
                                        }.coerceAtLeast(0)
                                        FloatingIslandNavigationBar(
                                            selectedIndex = selectedIndex,
                                            itemCount = visibleTabs.size,
                                            alwaysShowLabel = alwaysShowLabel,
                                            density = navPillDensity,
                                        ) {
                                            visibleTabs.forEach { tab ->
                                                val selected = tabNavigator.current::class == tab::class
                                                val lastClickTime = remember { androidx.compose.runtime.mutableLongStateOf(0L) }
                                                FloatingIslandNavItem(
                                                    selected = selected,
                                                    onClick = {
                                                        val now = System.currentTimeMillis()
                                                        if (selected && now - lastClickTime.longValue < 350L) {
                                                            lastClickTime.longValue = 0L
                                                            scope.launch {
                                                                if (tab is eu.kanade.tachiyomi.ui.home.HomeTab) {
                                                                    eu.kanade.tachiyomi.ui.discover.TrackingTab.onDoubleTapNav()
                                                                } else {
                                                                    tab.onReselect(navigator)
                                                                }
                                                            }
                                                        } else {
                                                            lastClickTime.longValue = now
                                                            if (!selected) {
                                                                tabNavigator.current = tab
                                                            } else {
                                                                scope.launch { tab.onReselect(navigator) }
                                                            }
                                                        }
                                                    },
                                                    icon = { NavigationIconItem(tab) },
                                                    label = tab.options.title,
                                                    alwaysShowLabel = alwaysShowLabel,
                                                    density = navPillDensity,
                                                    modifier = Modifier.weight(
                                                        navPillItemWeight(selected, alwaysShowLabel, navPillDensity),
                                                    ),
                                                )
                                            }
                                        }
                                    } else {
                                        NavigationBar {
                                            visibleTabs.forEach {
                                                NavigationBarItem(it, alwaysShowLabel)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    },
                    contentWindowInsets = WindowInsets(0),
                ) { contentPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(contentPadding)
                            .consumeWindowInsets(contentPadding),
                    ) {
                        AnimatedContent(
                            targetState = tabNavigator.current,
                            transitionSpec = {
                                materialFadeThroughIn(
                                    initialScale = 0.96f,
                                    durationMillis = TAB_FADE_DURATION,
                                ) togetherWith
                                    materialFadeThroughOut(durationMillis = TAB_FADE_DURATION)
                            },
                            label = "tabContent",
                        ) {
                            tabNavigator.saveableState(key = "currentTab", it) {
                                it.Content()
                            }
                        }
                    }
                }
            }

            val goToStartScreen = {
                if (effectiveStartTab != navStyle.moreTab) {
                    tabNavigator.current = effectiveStartTab
                } else {
                    tabNavigator.current = if (showHomeTab) HomeTab else LibraryTab
                }
            }
            BackHandler(
                enabled = (tabNavigator.current == navStyle.moreTab || tabNavigator.current != effectiveStartTab) &&
                    (tabNavigator.current != LibraryTab || effectiveStartTab != navStyle.moreTab),
                onBack = goToStartScreen,
            )

            LaunchedEffect(Unit) {
                launch {
                    librarySearchEvent.receiveAsFlow().collectLatest {
                        goToStartScreen()
                        when (effectiveStartTab) {
                            LibraryTab -> LibraryTab.search(it)
                            AnimeLibraryTab -> AnimeLibraryTab.search(it)
                            MangaLibraryTab -> MangaLibraryTab.search(it)
                            else -> {}
                        }
                    }
                }
                launch {
                    openTabEvent.receiveAsFlow().collectLatest {
                        tabNavigator.current = when (it) {
                            is Tab.Home -> if (showHomeTab) HomeTab else LibraryTab

                            is Tab.AnimeLib -> LibraryTab

                            is Tab.Library -> LibraryTab

                            is Tab.Updates -> UpdatesTab

                            is Tab.History -> HistoriesTab

                            is Tab.Discover -> {
                                HomeTab.activeSubTab.value = 1
                                HomeTab
                            }

                            is Tab.Browse -> {
                                if (it.toExtensions) {
                                    if (!it.anime) {
                                        BrowseTab.showExtension()
                                    } else {
                                        BrowseTab.showAnimeExtension()
                                    }
                                }
                                BrowseTab
                            }

                            is Tab.More -> MoreTab
                        }

                        if (it is Tab.AnimeLib && it.animeIdToOpen != null) {
                            navigator.push(AnimeScreen(it.animeIdToOpen))
                        }
                        if (it is Tab.Library && it.mangaIdToOpen != null) {
                            navigator.push(MangaScreen(it.mangaIdToOpen))
                        }
                        if (it is Tab.More && it.toDownloads) {
                            navigator.push(DownloadsTab)
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun RowScope.NavigationBarItem(
        tab: eu.kanade.presentation.util.Tab,
        // SY -->
        alwaysShowLabel: Boolean,
        // SY <--
    ) {
        val tabNavigator = LocalTabNavigator.current
        val navigator = LocalNavigator.currentOrThrow
        val scope = rememberCoroutineScope()
        val selected = tabNavigator.current::class == tab::class
        val lastClickTime = remember { androidx.compose.runtime.mutableLongStateOf(0L) }
        M3NavigationBarItem(
            selected = selected,
            onClick = {
                val now = System.currentTimeMillis()
                if (selected && now - lastClickTime.longValue < 350L) {
                    lastClickTime.longValue = 0L
                    scope.launch {
                        if (tab is eu.kanade.tachiyomi.ui.home.HomeTab) {
                            eu.kanade.tachiyomi.ui.discover.TrackingTab.onDoubleTapNav()
                        } else {
                            tab.onReselect(navigator)
                        }
                    }
                } else {
                    lastClickTime.longValue = now
                    if (!selected) {
                        tabNavigator.current = tab
                    } else {
                        scope.launch { tab.onReselect(navigator) }
                    }
                }
            },
            icon = { NavigationIconItem(tab) },
            label = {
                Text(
                    text = tab.options.title,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            alwaysShowLabel = alwaysShowLabel,
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = Color.White,
                selectedTextColor = Color.White,
                unselectedIconColor = Color.White,
                unselectedTextColor = Color.White,
                indicatorColor = Color.White.copy(alpha = 0.16f),
            ),
        )
    }

    @Composable
    fun NavigationRailItem(
        tab: eu.kanade.presentation.util.Tab,
        // SY -->
        alwaysShowLabel: Boolean,
        // SY <--
    ) {
        val tabNavigator = LocalTabNavigator.current
        val navigator = LocalNavigator.currentOrThrow
        val scope = rememberCoroutineScope()
        val selected = tabNavigator.current::class == tab::class
        val lastRailClickTime = remember { androidx.compose.runtime.mutableLongStateOf(0L) }
        M3NavigationRailItem(
            selected = selected,
            onClick = {
                val now = System.currentTimeMillis()
                if (selected && now - lastRailClickTime.longValue < 350L) {
                    lastRailClickTime.longValue = 0L
                    scope.launch {
                        if (tab is eu.kanade.tachiyomi.ui.home.HomeTab) {
                            eu.kanade.tachiyomi.ui.discover.TrackingTab.onDoubleTapNav()
                        } else {
                            tab.onReselect(navigator)
                        }
                    }
                } else {
                    lastRailClickTime.longValue = now
                    if (!selected) {
                        tabNavigator.current = tab
                    } else {
                        scope.launch { tab.onReselect(navigator) }
                    }
                }
            },
            icon = { NavigationIconItem(tab) },
            label = {
                Text(
                    text = tab.options.title,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            alwaysShowLabel = alwaysShowLabel,
            colors = NavigationRailItemDefaults.colors(
                selectedIconColor = Color.White,
                selectedTextColor = Color.White,
                unselectedIconColor = Color.White,
                unselectedTextColor = Color.White,
                indicatorColor = Color.White.copy(alpha = 0.16f),
            ),
        )
    }

            is TabEvent.AnimeLibrary -> {
                if (it.query != null) resultEventBus.sendResult(AnimeLibrarySearchEvent(it.query))
                TopLevelRoute.AnimeLibrary
            }

                    BrowseTab::class.isInstance(tab) -> {
                        val count by produceState(initialValue = 0) {
                            val pref = context.appGraph.sourcePreferences
                            combine(
                                pref.extensionUpdatesCount.changes(),
                                pref.animeExtensionUpdatesCount.changes(),
                            ) { extCount, animeExtCount -> extCount + animeExtCount }
                                .collectLatest { value = it }
                        }
                        if (count > 0) {
                            Badge {
                                val desc = pluralStringResource(
                                    MR.plurals.update_check_notification_ext_updates,
                                    count = count,
                                    count,
                                )
                                Text(
                                    text = count.toString(),
                                    modifier = Modifier.semantics { contentDescription = desc },
                                )
                            }
                        }
                    }
                }
            },
        ) {
            tab.options.icon?.let { painter ->
                Icon(
                    painter = painter,
                    contentDescription = tab.options.title,
                    tint = LocalContentColor.current,
                )
            }
        }
        tabNavigator.replaceAll(route)

    suspend fun search(query: String) {
        librarySearchEvent.send(query)
    }

    suspend fun openTab(tab: Tab) {
        openTabEvent.send(tab)
    }

    suspend fun showBottomNav(show: Boolean) {
        showBottomNavEvent.send(show)
    }

    sealed interface Tab {
        data object Home : Tab
        data class AnimeLib(val animeIdToOpen: Long? = null) : Tab
        data class Library(val mangaIdToOpen: Long? = null) : Tab
        data object Updates : Tab
        data object History : Tab
        data object Discover : Tab
        data class Browse(val toExtensions: Boolean = false, val anime: Boolean = false) : Tab
        data class More(val toDownloads: Boolean) : Tab
    }
}

