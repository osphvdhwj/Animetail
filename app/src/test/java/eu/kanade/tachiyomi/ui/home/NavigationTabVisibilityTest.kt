package eu.kanade.tachiyomi.ui.home

import eu.kanade.domain.ui.model.StartScreen
import io.mockk.mockk
import io.mockk.verifySequence
import mihon.core.navigation.AnimeRoute
import mihon.core.navigation.DownloadQueueRoute
import mihon.core.navigation.ExtensionListRoute
import mihon.core.navigation.MangaRoute
import org.junit.Assert.assertEquals
import org.junit.Test

class NavigationTabVisibilityTest {

    @Test
    fun lastUsedStartScreenRestoresEveryPersistedTopLevelDestination() {
        assertEquals(TopLevelRoute.Home, resolveLastUsedStartTab("HOME"))
        assertEquals(TopLevelRoute.AnimeLibrary, resolveLastUsedStartTab("ANIME"))
        assertEquals(TopLevelRoute.MangaLibrary, resolveLastUsedStartTab("MANGA"))
        assertEquals(TopLevelRoute.Updates, resolveLastUsedStartTab("UPDATES"))
        assertEquals(TopLevelRoute.History, resolveLastUsedStartTab("HISTORY"))
        assertEquals(TopLevelRoute.Browse, resolveLastUsedStartTab("BROWSE"))
        assertEquals(TopLevelRoute.Tracker, resolveLastUsedStartTab("TRACKER"))
        assertEquals(TopLevelRoute.More, resolveLastUsedStartTab("MORE"))
    }

    @Test
    fun invalidOrEmptyLastUsedPreferenceFallsBackToHome() {
        assertEquals(TopLevelRoute.Home, resolveLastUsedStartTab(""))
        assertEquals(TopLevelRoute.Home, resolveLastUsedStartTab("REMOVED_TAB"))
    }

    @Test
    fun configuredVisibleTabIsPreserved() {
        assertEquals(
            TopLevelRoute.MangaLibrary,
            resolveStartTab(TopLevelRoute.MangaLibrary, listOf(TopLevelRoute.AnimeLibrary, TopLevelRoute.MangaLibrary)),
        )
    }

    @Test
    fun hiddenConfiguredTabFallsBackToFirstVisibleTab() {
        assertEquals(
            TopLevelRoute.AnimeLibrary,
            resolveStartTab(TopLevelRoute.MangaLibrary, listOf(TopLevelRoute.AnimeLibrary, TopLevelRoute.More)),
        )
    }

    @Test
    fun emptyNavigationFallsBackToMore() {
        assertEquals(TopLevelRoute.More, resolveStartTab(TopLevelRoute.AnimeLibrary, emptyList()))
    }

    @Test
    fun hiddenTabEventsResolveToFirstVisibleTab() {
        val visibleTabs = listOf(TopLevelRoute.MangaLibrary, TopLevelRoute.More)

        assertEquals(TopLevelRoute.MangaLibrary, resolveTabEventRoute(TabEvent.Home, false, visibleTabs))
        assertEquals(TopLevelRoute.MangaLibrary, resolveTabEventRoute(TabEvent.AnimeLibrary(), false, visibleTabs))
        assertEquals(TopLevelRoute.MangaLibrary, resolveTabEventRoute(TabEvent.Updates, false, visibleTabs))
        assertEquals(TopLevelRoute.MangaLibrary, resolveTabEventRoute(TabEvent.History, false, visibleTabs))
        assertEquals(TopLevelRoute.MangaLibrary, resolveTabEventRoute(TabEvent.Browse(), false, visibleTabs))
    }

    @Test
    fun homeEventRespectsHomeTabPreferenceAndVisibility() {
        val visibleTabs = listOf(TopLevelRoute.Home, TopLevelRoute.AnimeLibrary)

        assertEquals(TopLevelRoute.Home, resolveTabEventRoute(TabEvent.Home, true, visibleTabs))
        assertEquals(TopLevelRoute.AnimeLibrary, resolveTabEventRoute(TabEvent.Home, false, visibleTabs))
        assertEquals(
            TopLevelRoute.AnimeLibrary,
            resolveTabEventRoute(TabEvent.Home, true, listOf(TopLevelRoute.AnimeLibrary)),
        )
    }

    @Test
    fun allHiddenTabsFallBackToMore() {
        assertEquals(TopLevelRoute.More, resolveTabEventRoute(TabEvent.History, false, emptyList()))
        assertEquals(TopLevelRoute.More, resolveTabEventRoute(TabEvent.More(toDownloads = true), false, emptyList()))
    }

    @Test
    fun activeTabIsReconciledAfterEachVisibilityPreferenceChange() {
        var activeTab = TopLevelRoute.MangaLibrary
        var visibleTabs = listOf(TopLevelRoute.AnimeLibrary, TopLevelRoute.More)

        activeTab = resolveStartTab(activeTab, visibleTabs)
        assertEquals(TopLevelRoute.AnimeLibrary, activeTab)

        visibleTabs = listOf(TopLevelRoute.Tracker, TopLevelRoute.More)
        activeTab = resolveStartTab(activeTab, visibleTabs)
        assertEquals(TopLevelRoute.Tracker, activeTab)

        visibleTabs = listOf(TopLevelRoute.More)
        activeTab = resolveStartTab(activeTab, visibleTabs)
        assertEquals(TopLevelRoute.More, activeTab)
        assertEquals(activeTab, resolveStartTab(activeTab, visibleTabs))
    }

    @Test
    fun everyHiddenTopLevelRouteReconcilesToAVisibleRoute() {
        val hiddenTabs = listOf(
            TopLevelRoute.Home,
            TopLevelRoute.AnimeLibrary,
            TopLevelRoute.MangaLibrary,
            TopLevelRoute.Updates,
            TopLevelRoute.History,
            TopLevelRoute.Browse,
        )
        val visibleTabs = listOf(TopLevelRoute.Tracker, TopLevelRoute.More)

        hiddenTabs.forEach { activeTab ->
            val reconciled = resolveStartTab(activeTab, visibleTabs)
            assertEquals(TopLevelRoute.Tracker, reconciled)
            assertEquals(true, reconciled in visibleTabs)
        }
    }


    @Test
    fun hiddenEntryTabPayloadsKeepTheirDetailDestinations() {
        val visibleTabs = listOf(TopLevelRoute.More)
        val animeEvent = TabEvent.AnimeLibrary(animeIdToOpen = 17L)
        val mangaEvent = TabEvent.MangaLibrary(mangaIdToOpen = 29L)

        assertEquals(TopLevelRoute.More, resolveTabEventRoute(animeEvent, false, visibleTabs))
        assertEquals(AnimeRoute(17L), tabEventPayloadRoute(animeEvent))

        assertEquals(TopLevelRoute.More, resolveTabEventRoute(mangaEvent, false, visibleTabs))
        assertEquals(MangaRoute(29L), tabEventPayloadRoute(mangaEvent))
    }

    @Test
    fun downloadsPayloadKeepsItsDestinationWhenMoreIsNotVisible() {
        val event = TabEvent.More(toDownloads = true)

        assertEquals(TopLevelRoute.More, resolveTabEventRoute(event, false, emptyList()))
        assertEquals(DownloadQueueRoute, tabEventPayloadRoute(event))
    }


    @Test
    fun everyStartScreenPreservesItsRouteWhenAllTabsAreVisible() {
        val allVisibleTabs = listOf(
            TopLevelRoute.Home,
            TopLevelRoute.AnimeLibrary,
            TopLevelRoute.MangaLibrary,
            TopLevelRoute.Updates,
            TopLevelRoute.History,
            TopLevelRoute.Browse,
            TopLevelRoute.Tracker,
            TopLevelRoute.More,
        )

        StartScreen.values().forEach { startScreen ->
            assertEquals(startScreen.tab, resolveStartTab(startScreen.tab, allVisibleTabs))
        }
    }

    @Test
    fun everyStartScreenFallsBackToFirstVisibleTabWhenItsRouteIsHidden() {
        val visibleTabs = listOf(TopLevelRoute.Tracker, TopLevelRoute.More)

        StartScreen.values().forEach { startScreen ->
            assertEquals(TopLevelRoute.Tracker, resolveStartTab(startScreen.tab, visibleTabs))
        }
    }

    @Test
    fun everyStartScreenFallsBackToMoreWhenNoTabsAreVisible() {
        StartScreen.values().forEach { startScreen ->
            assertEquals(TopLevelRoute.More, resolveStartTab(startScreen.tab, emptyList()))
        }
    }

    @Test
    fun configuredMoreRouteIsPreservedOrFallsBackSafely() {
        assertEquals(
            TopLevelRoute.More,
            resolveStartTab(TopLevelRoute.More, listOf(TopLevelRoute.AnimeLibrary, TopLevelRoute.More)),
        )
        assertEquals(
            TopLevelRoute.AnimeLibrary,
            resolveStartTab(TopLevelRoute.More, listOf(TopLevelRoute.AnimeLibrary)),
        )
        assertEquals(TopLevelRoute.More, resolveStartTab(TopLevelRoute.More, emptyList()))
    }


    @Test
    fun hiddenBrowseExtensionEventsKeepTheirAnimeOrMangaDestination() {
        val visibleTabs = listOf(TopLevelRoute.AnimeLibrary, TopLevelRoute.More)

        assertEquals(
            ExtensionListRoute(isAnime = true),
            tabEventStandaloneRoute(TabEvent.Browse(toExtensions = true, anime = true), visibleTabs),
        )
        assertEquals(
            ExtensionListRoute(isAnime = false),
            tabEventStandaloneRoute(TabEvent.Browse(toExtensions = true, anime = false), visibleTabs),
        )
    }

    @Test
    fun visibleBrowseKeepsItsExistingResultEventPath() {
        val visibleTabs = listOf(TopLevelRoute.Browse, TopLevelRoute.More)

        assertEquals(
            null,
            tabEventStandaloneRoute(TabEvent.Browse(toExtensions = true, anime = true), visibleTabs),
        )
        assertEquals(
            null,
            tabEventStandaloneRoute(TabEvent.Browse(toExtensions = false), emptyList()),
        )
    }

    @Test
    fun hiddenBrowseExtensionRouteClearsDetailStackBeforeOpening() {
        listOf(ExtensionListRoute(isAnime = true), ExtensionListRoute(isAnime = false)).forEach { route ->
            val navigator = mockk<mihon.core.navigation.Navigator>(relaxed = true)

            navigateToStandaloneExtensions(navigator, route)

            verifySequence {
                navigator.popToRoot()
                navigator.push(route)
            }
        }
    }

}
