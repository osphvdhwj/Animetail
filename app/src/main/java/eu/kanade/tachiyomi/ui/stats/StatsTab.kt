package eu.kanade.tachiyomi.ui.stats

import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import cafe.adriel.voyager.navigator.tab.LocalTabNavigator
import cafe.adriel.voyager.navigator.tab.TabOptions
import eu.kanade.presentation.components.TabbedScreen
import eu.kanade.presentation.util.Tab
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.stats.anime.animeStatsTab
import eu.kanade.tachiyomi.ui.stats.manga.mangaStatsTab
import eu.kanade.tachiyomi.ui.stats.profile.profileStatsTab
import kotlinx.collections.immutable.persistentListOf
import tachiyomi.i18n.MR

/**
 * Main Statistics tab with sub-tabs for Anime Stats, Manga Stats, and Profile Tracker Sync.
 */
data object StatsTab : Tab {

    val tabs = persistentListOf(
        animeStatsTab(),
        mangaStatsTab(),
    )
    val state = rememberPagerState { tabs.size }
    // KMK -->
    val feedScreenModel = metroViewModel<FeedScreenModel>()
    // KMK <--

    TabbedScreen(
        titleRes = MR.strings.label_stats,
        tabs = tabs,
        state = state,
        feedScreenModel = feedScreenModel,
    )

        val tabs = persistentListOf(
            animeStatsTab(),
            mangaStatsTab(),
            profileStatsTab(),
        )
        val state = rememberPagerState { tabs.size }

        TabbedScreen(
            titleRes = MR.strings.label_stats,
            tabs = tabs,
            state = state,
        )

        LaunchedEffect(Unit) {
            (context as? MainActivity)?.ready = true
        }
    }
}
