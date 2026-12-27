package eu.kanade.tachiyomi.ui.home

import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.graphics.ExperimentalAnimationGraphicsApi
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.util.fastFilter
import androidx.compose.ui.util.fastForEach
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.result.LocalResultEventBus
import androidx.navigation3.runtime.result.ResultEffect
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.domain.ui.model.NavBarStyle
import eu.kanade.domain.ui.model.NavPillDensity
import eu.kanade.domain.ui.model.StartScreen
import eu.kanade.presentation.components.FloatingIslandNavigationBar
import eu.kanade.presentation.components.FloatingIslandNavItem
import eu.kanade.presentation.components.navPillItemWeight
import eu.kanade.presentation.util.rememberAnimatedVectorPainter
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.browse.BrowseShowExtensionsEvent
import eu.kanade.tachiyomi.ui.browse.BrowseTab
import eu.kanade.tachiyomi.ui.history.HistoriesTab
import eu.kanade.tachiyomi.ui.library.SecretCategoryLock
import eu.kanade.tachiyomi.ui.library.anime.AnimeLibrarySearchEvent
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
import eu.kanade.tachiyomi.ui.discover.TrackingTab
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.serialization.Serializable
import mihon.app.di.appGraph
import mihon.core.navigation.AnimeRoute
import mihon.core.navigation.DownloadQueueRoute
import mihon.core.navigation.ExtensionListRoute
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
import tachiyomi.presentation.core.design.AppearanceSurfaceCategory
import tachiyomi.presentation.core.design.appearanceSurface
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

@Serializable
sealed interface TopLevelRoute : NavKey {

    val reselectEventKey: String
        get() = "TabReselectEvent:$this"

    @Composable
    fun isEnabled(uiPreferences: UiPreferences, showHomeTab: Boolean): Boolean = true

    @Composable
    fun options(isSelected: Boolean): TabOptions

    @Serializable
    data object Home : TopLevelRoute {
        @Composable
        override fun isEnabled(uiPreferences: UiPreferences, showHomeTab: Boolean): Boolean = showHomeTab

        @Composable
        override fun options(isSelected: Boolean): TabOptions {
            return TabOptions(
                title = stringResource(MR.strings.label_home),
                icon = rememberVectorPainter(Icons.Outlined.Home),
            )
        }
    }

    @Serializable
    data object AnimeLibrary : TopLevelRoute {
        @Composable
        override fun isEnabled(uiPreferences: UiPreferences, showHomeTab: Boolean): Boolean {
            val showNavAnime by uiPreferences.showNavAnime.collectAsState()
            return showNavAnime
        }

        @OptIn(ExperimentalAnimationGraphicsApi::class)
        @Composable
        override fun options(isSelected: Boolean): TabOptions {
            val image = AnimatedImageVector.animatedVectorResource(R.drawable.anim_animelibrary_leave)
            return TabOptions(
                title = stringResource(AYMR.strings.label_anime_library),
                icon = rememberAnimatedVectorPainter(image, isSelected),
            )
        }
    }

    @Serializable
    data object MangaLibrary : TopLevelRoute {
        @Composable
        override fun isEnabled(uiPreferences: UiPreferences, showHomeTab: Boolean): Boolean {
            val showNavManga by uiPreferences.showNavManga.collectAsState()
            return showNavManga
        }

        @OptIn(ExperimentalAnimationGraphicsApi::class)
        @Composable
        override fun options(isSelected: Boolean): TabOptions {
            val image = AnimatedImageVector.animatedVectorResource(R.drawable.anim_library_enter)
            return TabOptions(
                title = stringResource(AYMR.strings.label_manga_library),
                icon = rememberAnimatedVectorPainter(image, isSelected),
            )
        }
    }

    @Serializable
    data object Updates : TopLevelRoute {
        @Composable
        override fun isEnabled(uiPreferences: UiPreferences, showHomeTab: Boolean): Boolean {
            val showNavUpdates by uiPreferences.showNavUpdates.collectAsState()
            return showNavUpdates
        }

        @Composable
        override fun options(isSelected: Boolean): TabOptions {
            val image = AnimatedImageVector.animatedVectorResource(R.drawable.anim_updates_enter)
            return TabOptions(
                title = stringResource(MR.strings.label_recent_updates),
                icon = rememberAnimatedVectorPainter(image, isSelected),
            )
        }
    }

    @Serializable
    data object History : TopLevelRoute {
        @Composable
        override fun isEnabled(uiPreferences: UiPreferences, showHomeTab: Boolean): Boolean {
            val showNavHistory by uiPreferences.showNavHistory.collectAsState()
            return showNavHistory
        }

        @Composable
        override fun options(isSelected: Boolean): TabOptions {
            val image = AnimatedImageVector.animatedVectorResource(R.drawable.anim_history_enter)
            return TabOptions(
                title = stringResource(MR.strings.history),
                icon = rememberAnimatedVectorPainter(image, isSelected),
            )
        }
    }

    @Serializable
    data object Browse : TopLevelRoute {
        @Composable
        override fun isEnabled(uiPreferences: UiPreferences, showHomeTab: Boolean): Boolean {
            val showNavBrowse by uiPreferences.showNavBrowse.collectAsState()
            return showNavBrowse
        }

        @Composable
        override fun options(isSelected: Boolean): TabOptions {
            val image = AnimatedImageVector.animatedVectorResource(R.drawable.anim_browse_enter)
            return TabOptions(
                title = stringResource(MR.strings.browse),
                icon = rememberAnimatedVectorPainter(image, isSelected),
            )
        }
    }

    @Serializable
    data object Tracker : TopLevelRoute {
        @Composable
        override fun isEnabled(uiPreferences: UiPreferences, showHomeTab: Boolean): Boolean {
            val showNavDiscover by uiPreferences.showNavDiscover.collectAsState()
            return showNavDiscover
        }

        @Composable
        override fun options(isSelected: Boolean): TabOptions = TabOptions(
            title = "Tracker",
            icon = rememberVectorPainter(Icons.Outlined.FactCheck),
        )
    }

    @Serializable
    data object More : TopLevelRoute {
        @Composable
        override fun options(isSelected: Boolean): TabOptions {
            val enter = AnimatedImageVector.animatedVectorResource(R.drawable.anim_more_enter)
            val exit = AnimatedImageVector.animatedVectorResource(R.drawable.animated_more_exit)
            return TabOptions(
                title = stringResource(MR.strings.label_more),
                icon = rememberAnimatedVectorPainter(enter, exit, isSelected),
            )
        }
    }
}

@Composable
fun HomeScreen() {
    val context = LocalContext.current
    val appGraph = remember(context) { context.appGraph }
    val uiPreferences = appGraph.uiPreferences
    val navStyle by uiPreferences.navStyle.collectAsState()
    val bottomBarStyle by uiPreferences.navBarStyle.collectAsState()
    val navPillDensity by uiPreferences.navPillDensity.collectAsState()
    val navigator = LocalNavigator.current
    val resultEventBus = LocalResultEventBus.current
    val alwaysShowLabel by uiPreferences.bottomBarLabels.collectAsState()

    val activity = context as? ComponentActivity
    val preferences = appGraph.preferenceStore
    val castManager by produceState<CastManager?>(initialValue = null, activity, preferences) {
        if (activity != null) {
            // Google Play Services probing and CastContext initialization are synchronous. Let the
            // Home shell present its first frame before creating the cast manager on Main.
            withFrameNanos { }
            value = CastManager(activity, preferences)
        }
    }

    DisposableEffect(castManager) {
        onDispose { castManager?.cleanup() }
    }

    LaunchedEffect(castManager) {
        val manager = castManager ?: return@LaunchedEffect
        // The direct backend only scans while the cast sheet is open.
        if (manager.backend == CastBackend.GOOGLE_CAST) manager.startDeviceDiscovery()
        manager.reconnect()
    }

    val showHomeTab by uiPreferences.showHomeTab.collectAsState()
    val startScreenPref by uiPreferences.startScreen.collectAsState()
    val lastUsedTabName by uiPreferences.lastUsedTabName.collectAsState()

    val visibleTabs = navStyle.tabs.fastFilter { it.isEnabled(uiPreferences, showHomeTab) }
    val configuredStartTab = remember(startScreenPref, lastUsedTabName) {
        if (startScreenPref == StartScreen.LAST_USED) {
            resolveLastUsedStartTab(lastUsedTabName)
        } else {
            startScreenPref.tab
        }
    }
    val effectiveStartTab = remember(configuredStartTab, visibleTabs) {
        resolveStartTab(configuredStartTab, visibleTabs)
    }

    val tabNavigator = rememberNavigator(effectiveStartTab)
    LaunchedEffect(tabNavigator.current) {
        (tabNavigator.current as? TopLevelRoute)?.let { route ->
            uiPreferences.lastUsedTabName.set(route.toPreferenceKey())
        }
    }
    LaunchedEffect(visibleTabs, tabNavigator.current) {
        if (tabNavigator.current !in visibleTabs) {
            tabNavigator.replaceAll(resolveStartTab(tabNavigator.current as? TopLevelRoute ?: TopLevelRoute.More, visibleTabs))
        }
    }
    var bottomNavVisible by remember { mutableStateOf(true) }

    ResultEffect<ShowBottomNavEvent> {
        bottomNavVisible = it.visible
    }

    val tabletUi = isTabletUi()
    Row(modifier = Modifier.fillMaxSize()) {
        if (tabletUi) {
            NavigationRail {
                visibleTabs.fastForEach {
                        NavigationRailItem(it, tabNavigator, alwaysShowLabel)
                    }
            }
        }
        Scaffold(
            bottomBar = {
                if (!tabletUi) {
                    Column {
                        val currentCastManager = castManager
                        val isConnected =
                            currentCastManager?.castState?.collectAsState()?.value == CastManager.CastState.CONNECTED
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
                            when {
                                dlnaConnected -> DlnaMiniController(miniPlayerModifier)
                                currentCastManager != null -> {
                                    CastMiniController(castManager = currentCastManager, modifier = miniPlayerModifier)
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = bottomNavVisible && tabNavigator.current != navStyle.moreTab,
                            enter = expandVertically(),
                            exit = shrinkVertically(),
                        ) {
                            when (bottomBarStyle) {
                                NavBarStyle.STANDARD -> NavigationBar(
                                    modifier = Modifier.appearanceSurface(
                                        shape = RectangleShape,
                                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                        accentTint = MaterialTheme.colorScheme.primary,
                                        borderColor = Color.Transparent,
                                        borderWidth = 0.dp,
                                        shadowElevation = 0.dp,
                                        category = AppearanceSurfaceCategory.NAVIGATION,
                                    ),
                                    containerColor = Color.Transparent,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                ) {
                                    visibleTabs.fastForEach {
                                        NavigationBarItem(it, tabNavigator, alwaysShowLabel)
                                    }
                                }

                                NavBarStyle.FLOATING_PILL -> {
                                    val selectedIndex = visibleTabs.indexOf(tabNavigator.current).coerceAtLeast(0)
                                    FloatingIslandNavigationBar(
                                        selectedIndex = selectedIndex,
                                        itemCount = visibleTabs.size,
                                        alwaysShowLabel = alwaysShowLabel,
                                        density = navPillDensity,
                                    ) { effectiveDensity, effectiveAlwaysShowLabel ->
                                        visibleTabs.fastForEach { tab ->
                                            FloatingIslandNavigationItem(
                                                tab = tab,
                                                tabNavigator = tabNavigator,
                                                alwaysShowLabel = effectiveAlwaysShowLabel,
                                                density = effectiveDensity,
                                            )
                                        }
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
                        entry<TopLevelRoute.Tracker> {
                            TrackingTab()
                        }
                        entry<TopLevelRoute.More> {
                            MoreTab()
                        }
                    },
                )
            }
        }
    }

    // Leaving the library for another tab locks its secret categories again
    LaunchedEffect(tabNavigator.current) {
        SecretCategoryLock.onHomeTabShown(tabNavigator.current)
    }

    ResultEffect<TabEvent> {
        val requestedRoute = tabEventTargetRoute(it, showHomeTab)
        val route = resolveStartTab(requestedRoute, visibleTabs)

        // Do not dispatch screen-specific results to a tab hidden by user preferences.
        if (route == requestedRoute) {
            when (it) {
                is TabEvent.AnimeLibrary -> {
                    if (it.query != null) resultEventBus.sendResult(AnimeLibrarySearchEvent(it.query))
                }

                is TabEvent.MangaLibrary -> {
                    if (it.query != null) resultEventBus.sendResult(MangaLibrarySearchEvent(it.query))
                }

                is TabEvent.Browse -> {
                    if (it.toExtensions) resultEventBus.sendResult(BrowseShowExtensionsEvent(isAnime = it.anime))
                }

                else -> Unit
            }
        }

        tabNavigator.replaceAll(route)

        tabEventStandaloneRoute(it, visibleTabs)?.let { route -> navigateToStandaloneExtensions(navigator, route) }
        tabEventPayloadRoute(it)?.let { payloadRoute ->
            navigator.push(payloadRoute)
        }
    }
}

internal fun resolveLastUsedStartTab(preferenceKey: String): TopLevelRoute = when (preferenceKey) {
    "HOME" -> TopLevelRoute.Home
    "ANIME" -> TopLevelRoute.AnimeLibrary
    "MANGA" -> TopLevelRoute.MangaLibrary
    "UPDATES" -> TopLevelRoute.Updates
    "HISTORY" -> TopLevelRoute.History
    "BROWSE" -> TopLevelRoute.Browse
    "TRACKER" -> TopLevelRoute.Tracker
    "MORE" -> TopLevelRoute.More
    else -> TopLevelRoute.Home
}

private fun TopLevelRoute.toPreferenceKey(): String = when (this) {
    TopLevelRoute.Home -> "HOME"
    TopLevelRoute.AnimeLibrary -> "ANIME"
    TopLevelRoute.MangaLibrary -> "MANGA"
    TopLevelRoute.Updates -> "UPDATES"
    TopLevelRoute.History -> "HISTORY"
    TopLevelRoute.Browse -> "BROWSE"
    TopLevelRoute.Tracker -> "TRACKER"
    TopLevelRoute.More -> "MORE"
}

internal fun resolveStartTab(
    configuredTab: TopLevelRoute,
    visibleTabs: List<TopLevelRoute>,
): TopLevelRoute = configuredTab.takeIf { it in visibleTabs }
    ?: visibleTabs.firstOrNull()
    ?: TopLevelRoute.More

internal fun tabEventTargetRoute(event: TabEvent, showHomeTab: Boolean): TopLevelRoute = when (event) {
    is TabEvent.Home -> if (showHomeTab) TopLevelRoute.Home else TopLevelRoute.AnimeLibrary
    is TabEvent.AnimeLibrary -> TopLevelRoute.AnimeLibrary
    is TabEvent.MangaLibrary -> TopLevelRoute.MangaLibrary
    TabEvent.Updates -> TopLevelRoute.Updates
    TabEvent.History -> TopLevelRoute.History
    is TabEvent.Browse -> TopLevelRoute.Browse
    is TabEvent.More -> TopLevelRoute.More
}

internal fun resolveTabEventRoute(
    event: TabEvent,
    showHomeTab: Boolean,
    visibleTabs: List<TopLevelRoute>,
): TopLevelRoute = resolveStartTab(tabEventTargetRoute(event, showHomeTab), visibleTabs)


internal fun navigateToStandaloneExtensions(navigator: Navigator, route: ExtensionListRoute) {
    navigator.popToRoot()
    navigator.push(route)
}

internal fun tabEventStandaloneRoute(
    event: TabEvent,
    visibleTabs: List<TopLevelRoute>,
): ExtensionListRoute? = (event as? TabEvent.Browse)
    ?.takeIf { it.toExtensions && TopLevelRoute.Browse !in visibleTabs }
    ?.let { ExtensionListRoute(isAnime = it.anime) }

internal fun tabEventPayloadRoute(event: TabEvent): NavKey? = when (event) {
    is TabEvent.AnimeLibrary -> event.animeIdToOpen?.let(::AnimeRoute)
    is TabEvent.MangaLibrary -> event.mangaIdToOpen?.let(::MangaRoute)
    is TabEvent.More -> if (event.toDownloads) DownloadQueueRoute else null
    else -> null
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RowScope.FloatingIslandNavigationItem(
    tab: TopLevelRoute,
    tabNavigator: Navigator,
    alwaysShowLabel: Boolean,
    density: NavPillDensity,
) {
    val resultEventBus = LocalResultEventBus.current
    val selected = tabNavigator.current == tab
    val options = tab.options(selected)
    val onClick = {
        if (!selected) {
            tabNavigator.replaceAll(tab)
        } else {
            resultEventBus.sendResult(resultKey = tab.reselectEventKey, result = Unit)
        }
    }
    FloatingIslandNavItem(
        selected = selected,
        onClick = onClick,
        icon = { NavigationIconItem(tab, options) },
        label = options.title,
        alwaysShowLabel = alwaysShowLabel,
        density = density,
        onLongClick = {
            if (!selected) tabNavigator.replaceAll(tab)
            resultEventBus.sendResult(resultKey = tab.reselectEventKey, result = Unit)
        },
        modifier = Modifier.weight(navPillItemWeight(selected, alwaysShowLabel, density)),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RowScope.NavigationBarItem(
    tab: TopLevelRoute,
    tabNavigator: Navigator,
    alwaysShowLabel: Boolean,
) {
    val resultEventBus = LocalResultEventBus.current
    val selected = tabNavigator.current == tab
    val options = tab.options(selected)
    val onClick = {
        if (!selected) {
            tabNavigator.replaceAll(tab)
        } else {
            resultEventBus.sendResult(
                resultKey = tab.reselectEventKey,
                result = Unit,
            )
        }
    }
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        modifier = Modifier.combinedClickable(
            onClick = onClick,
            onLongClick = {
                if (!selected) {
                    tabNavigator.replaceAll(tab)
                }
                resultEventBus.sendResult(
                    resultKey = tab.reselectEventKey,
                    result = Unit,
                )
            },
        ),
        icon = { NavigationIconItem(tab, options) },
        label = {
            Text(
                text = options.title,
                style = MaterialTheme.typography.labelMedium,
                fontSize = TextUnit(11f, TextUnitType.Sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        alwaysShowLabel = alwaysShowLabel,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NavigationRailItem(
    tab: TopLevelRoute,
    tabNavigator: Navigator,
    alwaysShowLabel: Boolean,
) {
    val resultEventBus = LocalResultEventBus.current
    val selected = tabNavigator.current == tab
    val options = tab.options(selected)
    val onClick = {
        if (!selected) {
            tabNavigator.replaceAll(tab)
        } else {
            resultEventBus.sendResult(
                resultKey = tab.reselectEventKey,
                result = Unit,
            )
        }
    }
    NavigationRailItem(
        selected = selected,
        onClick = onClick,
        modifier = Modifier.combinedClickable(
            onClick = onClick,
            onLongClick = {
                if (!selected) {
                    tabNavigator.replaceAll(tab)
                }
                resultEventBus.sendResult(
                    resultKey = tab.reselectEventKey,
                    result = Unit,
                )
            },
        ),
        icon = { NavigationIconItem(tab, options) },
        label = {
            Text(
                text = options.title,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        alwaysShowLabel = alwaysShowLabel,
    )
}

@Composable
private fun NavigationIconItem(
    tab: TopLevelRoute,
    options: TabOptions,
) {
    val context = LocalContext.current
    BadgedBox(
        badge = {
            when (tab) {
                TopLevelRoute.Updates -> {
                    val count by produceState(initialValue = 0) {
                        val pref = context.appGraph.libraryPreferences
                        combine(
                            pref.newAnimeUpdatesCount.changes(),
                            pref.newMangaUpdatesCount.changes(),
                        ) { countAnime, countManga -> countAnime + countManga }
                            .collectLatest { value = if (pref.newShowUpdatesCount.get()) it else 0 }
                    }
                    if (count > 0) {
                        Badge {
                            val desc = pluralStringResource(
                                MR.plurals.notification_chapters_generic,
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

                TopLevelRoute.Browse -> {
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

                else -> {}
            }
        },
    ) {
        Icon(
            painter = options.icon,
            contentDescription = options.title,
            // TODO: https://issuetracker.google.com/u/0/issues/316327367
            tint = LocalContentColor.current,
        )
    }
}

sealed interface TabEvent {
    data object Home : TabEvent
    data class AnimeLibrary(val animeIdToOpen: Long? = null, val query: String? = null) : TabEvent
    data class MangaLibrary(val mangaIdToOpen: Long? = null, val query: String? = null) : TabEvent
    data object Updates : TabEvent
    data object History : TabEvent
    data class Browse(val toExtensions: Boolean = false, val anime: Boolean = false) : TabEvent
    data class More(val toDownloads: Boolean) : TabEvent
}

data class ShowBottomNavEvent(val visible: Boolean)

data class TabOptions(
    val title: String,
    val icon: Painter,
)

private const val TAB_FADE_DURATION = 200

private val spec = materialFadeThroughIn(
    initialScale = 1f,
    durationMillis = TAB_FADE_DURATION,
) togetherWith materialFadeThroughOut(durationMillis = TAB_FADE_DURATION)
