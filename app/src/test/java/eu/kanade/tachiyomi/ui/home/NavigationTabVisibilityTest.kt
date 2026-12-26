package eu.kanade.tachiyomi.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test

class NavigationTabVisibilityTest {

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
}
