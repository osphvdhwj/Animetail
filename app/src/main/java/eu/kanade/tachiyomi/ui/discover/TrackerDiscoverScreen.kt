package eu.kanade.tachiyomi.ui.discover

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.ui.discover.components.DailyALAiringRail
import eu.kanade.tachiyomi.ui.discover.components.DailyALAnimeRail
import eu.kanade.tachiyomi.ui.discover.components.DailyALMangaRail
import eu.kanade.tachiyomi.ui.discover.components.DailyALSegmentedPicker
import eu.kanade.tachiyomi.ui.discover.components.DailyALWebsiteSelector

@Composable
internal fun TrackerDiscoverScreen(
    screenModel: TrackingScreenModel,
    modifier: Modifier = Modifier,
) {
    val state by screenModel.state.collectAsState()
    val tracker by screenModel.selectedTracker.collectAsState()
    val query by screenModel.searchQuery.collectAsState()
    val airing by screenModel.airingSchedule.collectAsState()
    val trackedRail by screenModel.trackedRailState.collectAsState()
    val uriHandler = LocalUriHandler.current
    var isManga by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        // TrackingScreenModel loads the cache-first recommendations and airing schedule in init.
        // Only the personalized rail needs an explicit screen-entry load.
        screenModel.loadTrackedRail()
    }

    Column(modifier = modifier.fillMaxSize()) {
        DailyALWebsiteSelector(
            selectedTracker = tracker,
            isManga = isManga,
            onSelectTracker = screenModel::selectTracker,
            isTrackerLoggedIn = screenModel::isTrackerLoggedIn,
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = query.orEmpty(),
                onValueChange = screenModel::updateSearchQuery,
                modifier = Modifier.weight(1f),
                singleLine = true,
                label = { Text(if (isManga) "Search manga" else "Search anime") },
            )
            IconButton(onClick = { screenModel.loadTracking(forceRefresh = true) }) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Refresh recommendations")
            }
        }
        DailyALSegmentedPicker(
            selectedTab = if (isManga) 1 else 0,
            onSelectTab = { isManga = it == 1 },
            tabs = listOf(
                Triple(0, "Anime", Icons.Outlined.Movie),
                Triple(1, "Manga", Icons.Outlined.MenuBook),
            ),
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(onClick = { screenModel.loadAiringSchedule(forceRefresh = true) }) {
                Text("Refresh airing")
            }
        }

        when (val current = state) {
            TrackingState.Loading -> Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) { CircularProgressIndicator() }
            is TrackingState.Error -> Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(current.message, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = { screenModel.loadTracking(forceRefresh = true) }) { Text("Retry") }
            }
            is TrackingState.Success -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 28.dp, top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (!isManga && trackedRail is TrackedRailState.Success) {
                    val entries = trackedRail.items
                    if (entries.isNotEmpty()) {
                        item {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text("Continue from AniList", style = MaterialTheme.typography.titleMedium)
                                entries.take(12).forEach { entry ->
                                    TextButton(
                                        onClick = {
                                            uriHandler.openUri("https://anilist.co/anime/${entry.mediaId}")
                                        },
                                        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 2.dp),
                                    ) {
                                        Text("${entry.title}  ·  ${entry.progress}/${entry.total}")
                                    }
                                }
                            }
                        }
                    }
                }
                if (!isManga && airing.isNotEmpty()) {
                    item {
                        DailyALAiringRail(
                            title = "Airing this week",
                            items = airing.take(20),
                            onItemClick = { uriHandler.openUri("https://anilist.co/anime/${it.mediaId}") },
                        )
                    }
                }
                if (isManga) {
                    item {
                        DailyALMangaRail(
                            title = if (query.isNullOrBlank()) "Trending manga" else "Search results",
                            items = current.trendingManga,
                            onItemClick = {
                                val url = it.tracking_url.ifBlank { "https://anilist.co/manga/${it.remote_id}" }
                                uriHandler.openUri(url)
                            },
                        )
                    }
                    item {
                        DailyALMangaRail(
                            title = "Popular manga",
                            items = current.popularManga,
                            onItemClick = {
                                val url = it.tracking_url.ifBlank { "https://anilist.co/manga/${it.remote_id}" }
                                uriHandler.openUri(url)
                            },
                            showRank = true,
                        )
                    }
                } else {
                    item {
                        DailyALAnimeRail(
                            title = if (query.isNullOrBlank()) "Trending anime" else "Search results",
                            items = current.trendingAnime,
                            onItemClick = {
                                val url = it.tracking_url.ifBlank { "https://anilist.co/anime/${it.remote_id}" }
                                uriHandler.openUri(url)
                            },
                        )
                    }
                    item {
                        DailyALAnimeRail(
                            title = "Popular anime",
                            items = current.popularAnime,
                            onItemClick = {
                                val url = it.tracking_url.ifBlank { "https://anilist.co/anime/${it.remote_id}" }
                                uriHandler.openUri(url)
                            },
                            showRank = true,
                        )
                    }
                }
                if (current.isCached) {
                    item {
                        Text(
                            "Showing saved recommendations. Refresh to check for updates.",
                            modifier = Modifier.padding(horizontal = 16.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
