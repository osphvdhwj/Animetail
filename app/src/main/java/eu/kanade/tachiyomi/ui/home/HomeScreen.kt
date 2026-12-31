package eu.kanade.tachiyomi.ui.home

import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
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
import eu.kanade.tachiyomi.ui.library.manga.MangaLibraryTab
import eu.kanade.tachiyomi.ui.more.MoreTab
import eu.kanade.tachiyomi.ui.player.CastManager
import eu.kanade.tachiyomi.ui.player.cast.CastMiniController
import eu.kanade.tachiyomi.ui.updates.UpdatesTab
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import mihon.app.di.appGraph
import soup.compose.material.motion.animation.materialFadeThroughIn
import soup.compose.material.motion.animation.materialFadeThroughOut
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.NavigationBar
import tachiyomi.presentation.core.components.material.NavigationRail
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.design.LocalIosMode
import tachiyomi.presentation.core.design.LocalNavigationBarOverlayClearance
import tachiyomi.presentation.core.i18n.pluralStringResource
import tachiyomi.presentation.core.util.collectAsState

object HomeScreen : Screen() {

    private val librarySearchEvent = Channel<String>()
    private val openTabEvent = Channel<Tab>()
    private val showBottomNavEvent = Channel<Boolean>()

    private const val TAB_FADE_DURATION = 200
    private const val TAB_NAVIGATOR_KEY = "HomeTabs"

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
        val navPillStyle by uiPreferences.navPillStyle.collectAsState()
        val startScreenPref by uiPreferences.startScreen.collectAsState()
        val iosConfig = LocalIosMode.current
        val iosMotionActive = iosConfig.motionActive
        val iosSpeed = iosConfig.motionSpeed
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
                val lastClickTimes = remember { mutableMapOf<Any, Long>() }

                Scaffold(
                    containerColor = Color.Transparent,
                    startBar = {
                        if (isTabletUi()) {
                            NavigationRail {
                                navStyle.tabs
                                    .filter { it.isEnabled() }
                                    .forEach {
                                        NavigationRailItem(it, lastClickTimes)
                                    }
                            }
                        }
                    },
                    bottomBar = {
                        if (!isTabletUi()) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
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

                                if (navBarStyle != NavBarStyle.FLOATING_PILL) {
                                    AnimatedVisibility(
                                        visible = bottomNavVisible,
                                        enter = expandVertically(expandFrom = Alignment.Bottom),
                                        exit = shrinkVertically(shrinkTowards = Alignment.Bottom),
                                    ) {
                                        val visibleTabs = navStyle.tabs.filter { it.isEnabled() }
                                        NavigationBar(containerColor = DS.Surface.raised()) {
                                            visibleTabs.forEach {
                                                NavigationBarItem(it, alwaysShowLabel, lastClickTimes)
                                            }
                                        }
                                    }
                                } else {
                                    val visibleTabs = navStyle.tabs.filter { it.isEnabled() }
                                    val tabNavigator = LocalTabNavigator.current
                                    val selectedIndex = visibleTabs.indexOfFirst {
                                        it::class == tabNavigator.current::class
                                    }.coerceAtLeast(0)
                                    AnimatedVisibility(
                                        visible = bottomNavVisible,
                                        enter = expandVertically(expandFrom = Alignment.Bottom),
                                        exit = shrinkVertically(shrinkTowards = Alignment.Bottom),
                                    ) {
                                        FloatingIslandNavigationBar(
                                            selectedIndex = selectedIndex,
                                            itemCount = visibleTabs.size,
                                            style = navPillStyle,
                                        ) {
                                            visibleTabs.forEach { tab ->
                                                val selected = tabNavigator.current::class == tab::class
                                                FloatingIslandNavItem(
                                                    selected = selected,
                                                    onClick = {
                                                        val now = System.currentTimeMillis()
                                                        val key = tab::class
                                                        val last = lastClickTimes[key] ?: 0L
                                                        if (selected && now - last < 350L) {
                                                            lastClickTimes[key] = 0L
                                                            scope.launch {
                                                                if (tab is eu.kanade.tachiyomi.ui.home.HomeTab) {
                                                                    eu.kanade.tachiyomi.ui.discover.TrackingTab.onDoubleTapNav()
                                                                } else {
                                                                    tab.onReselect(navigator)
                                                                }
                                                            }
                                                        } else {
                                                            lastClickTimes[key] = now
                                                            if (!selected) {
                                                                tabNavigator.current = tab
                                                            } else {
                                                                scope.launch { tab.onReselect(navigator) }
                                                            }
                                                        }
                                                    },
                                                    icon = { NavigationIconItem(tab) },
                                                    label = tab.options.title,
                                                    style = navPillStyle,
                                                    modifier = Modifier.weight(
                                                        navPillItemWeight(navPillStyle, selected),
                                                    ),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    },
                    contentWindowInsets = WindowInsets(0),
                    provideHazeSource = false,
                ) { contentPadding ->
                    val useFloatingPill = !isTabletUi() && navBarStyle == NavBarStyle.FLOATING_PILL
                    val layoutDirection = LocalLayoutDirection.current
                    // The floating pill must sit over the page content, not over an empty
                    // strip. Drop the outer bottom padding for pill mode and pass the bar
                    // height as overlay clearance so nested tab content pads its own lists.
                    val contentLayoutPadding = if (useFloatingPill) {
                        PaddingValues(
                            start = contentPadding.calculateStartPadding(layoutDirection),
                            top = contentPadding.calculateTopPadding(),
                            end = contentPadding.calculateEndPadding(layoutDirection),
                            bottom = 0.dp,
                        )
                    } else {
                        contentPadding
                    }
                    val overlayClearance = if (useFloatingPill) {
                        contentPadding.calculateBottomPadding()
                    } else {
                        0.dp
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(contentLayoutPadding)
                            .consumeWindowInsets(contentLayoutPadding),
                    ) {
                        CompositionLocalProvider(
                            LocalNavigationBarOverlayClearance provides overlayClearance,
                        ) {
                            AnimatedContent(
                                targetState = tabNavigator.current,
                                transitionSpec = {
                                    if (iosMotionActive) {
                                        // Shared-axis slide by tab order with a short fade.
                                        val fromIndex = navStyle.tabs.indexOfFirst { it::class == initialState::class }
                                        val toIndex = navStyle.tabs.indexOfFirst { it::class == targetState::class }
                                        val forward = toIndex >= fromIndex
                                        val enter = slideInHorizontally(
                                            animationSpec = tween(
                                                durationMillis = (DS.Motion.durationStandard / iosSpeed).toInt(),
                                                easing = DS.Motion.easingIos,
                                            ),
                                        ) { width -> if (forward) width / 4 else -width / 4 } +
                                            fadeIn(
                                                animationSpec = tween(
                                                    durationMillis = (DS.Motion.durationTap / iosSpeed).toInt(),
                                                    easing = DS.Motion.easingIos,
                                                ),
                                            )
                                        val exit = slideOutHorizontally(
                                            animationSpec = tween(
                                                durationMillis = (DS.Motion.durationStandard / iosSpeed).toInt(),
                                                easing = DS.Motion.easingIos,
                                            ),
                                        ) { width -> if (forward) -width / 4 else width / 4 } +
                                            fadeOut(
                                                animationSpec = tween(
                                                    durationMillis = (DS.Motion.durationTap / iosSpeed).toInt(),
                                                    easing = DS.Motion.easingIos,
                                                ),
                                            )
                                        enter togetherWith exit
                                    } else {
                                        materialFadeThroughIn(
                                            initialScale = 0.96f,
                                            durationMillis = TAB_FADE_DURATION,
                                        ) togetherWith
                                            materialFadeThroughOut(durationMillis = TAB_FADE_DURATION)
                                    }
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
        lastClickTimes: MutableMap<Any, Long>,
    ) {
        val tabNavigator = LocalTabNavigator.current
        val navigator = LocalNavigator.currentOrThrow
        val scope = rememberCoroutineScope()
        val selected = tabNavigator.current::class == tab::class
        M3NavigationBarItem(
            selected = selected,
            onClick = {
                val now = System.currentTimeMillis()
                val key = tab::class
                val last = lastClickTimes[key] ?: 0L
                if (selected && now - last < 350L) {
                    lastClickTimes[key] = 0L
                    scope.launch {
                        if (tab is eu.kanade.tachiyomi.ui.home.HomeTab) {
                            eu.kanade.tachiyomi.ui.discover.TrackingTab.onDoubleTapNav()
                        } else {
                            tab.onReselect(navigator)
                        }
                    }
                } else {
                    lastClickTimes[key] = now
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
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            alwaysShowLabel = alwaysShowLabel,
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
            ),
        )
    }

    @Composable
    fun NavigationRailItem(
        tab: eu.kanade.presentation.util.Tab,
        lastClickTimes: MutableMap<Any, Long>,
    ) {
        val tabNavigator = LocalTabNavigator.current
        val navigator = LocalNavigator.currentOrThrow
        val scope = rememberCoroutineScope()
        val selected = tabNavigator.current::class == tab::class
        M3NavigationRailItem(
            selected = selected,
            onClick = {
                val now = System.currentTimeMillis()
                val key = tab::class
                val last = lastClickTimes[key] ?: 0L
                if (selected && now - last < 350L) {
                    lastClickTimes[key] = 0L
                    scope.launch {
                        if (tab is eu.kanade.tachiyomi.ui.home.HomeTab) {
                            eu.kanade.tachiyomi.ui.discover.TrackingTab.onDoubleTapNav()
                        } else {
                            tab.onReselect(navigator)
                        }
                    }
                } else {
                    lastClickTimes[key] = now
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
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            alwaysShowLabel = true,
            colors = NavigationRailItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
            ),
        )
    }

    @Composable
    private fun NavigationIconItem(tab: eu.kanade.presentation.util.Tab) {
        val context = LocalContext.current
        val badge = when {
            UpdatesTab::class.isInstance(tab) -> {
                val count by produceState(initialValue = 0) {
                    val pref = context.appGraph.libraryPreferences
                    combine(
                        pref.newAnimeUpdatesCount.changes(),
                        pref.newMangaUpdatesCount.changes(),
                    ) { countAnime, countManga -> countAnime + countManga }
                        .collectLatest { value = if (pref.newShowUpdatesCount.get()) it else 0 }
                }
                if (count > 0) {
                    BadgeContent(
                        count = count,
                        description = pluralStringResource(
                            MR.plurals.notification_chapters_generic,
                            count = count,
                            count,
                        ),
                    )
                } else {
                    null
                }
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
                    BadgeContent(
                        count = count,
                        description = pluralStringResource(
                            MR.plurals.update_check_notification_ext_updates,
                            count = count,
                            count,
                        ),
                    )
                } else {
                    null
                }
            }

            else -> null
        }
        val isStaticIconTab = tab is TrackingTab || tab is HomeTab
        val selected = LocalTabNavigator.current.current::class == tab::class
        val staticIconScale = animateFloatAsState(
            targetValue = if (isStaticIconTab && selected) 1.18f else 1f,
            animationSpec = DS.Motion.bouncy(),
            label = "static_nav_icon_scale",
        )
        val staticIconRotation = animateFloatAsState(
            targetValue = if (isStaticIconTab && selected) -10f else 0f,
            animationSpec = DS.Motion.pop(),
            label = "static_nav_icon_rotation",
        )
        val iosNav = LocalIosMode.current.enabled
        BadgedBox(
            badge = {
                if (badge != null) {
                    Badge(
                        // iOS Mode: lift the badge above the selected pill so it reads clearly outside it.
                        modifier = if (iosNav) Modifier.offset(y = (-4).dp) else Modifier,
                    ) {
                        Text(
                            text = badge.count.toString(),
                            modifier = Modifier.semantics { contentDescription = badge.description },
                        )
                    }
                }
            },
        ) {
            tab.options.icon?.let { painter ->
                Icon(
                    painter = painter,
                    contentDescription = if (badge == null) tab.options.title else null,
                    tint = LocalContentColor.current,
                    modifier = if (isStaticIconTab) {
                        Modifier.graphicsLayer {
                            scaleX = staticIconScale.value
                            scaleY = staticIconScale.value
                            rotationZ = staticIconRotation.value
                        }
                    } else {
                        Modifier
                    },
                )
            }
        }
    }

    private data class BadgeContent(
        val count: Int,
        val description: String,
    )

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

