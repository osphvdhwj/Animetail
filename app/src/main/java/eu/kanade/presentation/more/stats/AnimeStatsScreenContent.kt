package eu.kanade.presentation.more.stats

import eu.kanade.presentation.design.DS

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.LocalLibrary
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.more.stats.components.DonutSegment
import eu.kanade.presentation.more.stats.components.MultiTrackerStatsCard
import eu.kanade.presentation.more.stats.components.ScoreDistributionBarChart
import eu.kanade.presentation.more.stats.components.StatsDonutChart
import eu.kanade.presentation.more.stats.components.StatsItem
import eu.kanade.presentation.more.stats.components.StatsOverviewItem
import eu.kanade.presentation.more.stats.components.TopGenresWidget
import eu.kanade.presentation.more.stats.data.StatsData
import eu.kanade.presentation.util.toDurationString
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.SectionCard
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.plus
import kotlin.time.DurationUnit
import kotlin.time.toDuration

@Composable
fun AnimeStatsScreenContent(
    state: StatsScreenState.SuccessAnime,
    paddingValues: PaddingValues,
) {
    val statListState = rememberLazyListState()

    LazyColumn(
        state = statListState,
        contentPadding = paddingValues + PaddingValues(horizontal = DS.Spacing.lg, vertical = DS.Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
    ) {
        item(key = "scope") {
            Text(
                text = stringResource(TLMR.strings.stats_all_time),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item(key = "overview") { OverviewSection(state.overview) }
        item(key = "titles_stats") { TitlesStats(state.titles) }
        item(key = "episodes_stats") { EpisodeStats(state.episodes) }

        item(key = "status_donut") {
            val segments = listOf(
                DonutSegment("Watching", state.overview.watchingCount, Color(0xFF6366F1)),
                DonutSegment("Completed", state.overview.completedAnimeCount, Color(0xFF10B981)),
                DonutSegment("Plan to Watch", state.overview.planToWatchCount, Color(0xFF8B5CF6)),
                DonutSegment("On Hold", state.overview.onHoldCount, Color(0xFFF59E0B)),
                DonutSegment("Dropped", state.overview.droppedCount, Color(0xFFEF4444)),
            ).filter { it.count > 0 || state.overview.libraryAnimeCount == 0 }

            SectionCard(
                title = stringResource(TLMR.strings.stats_status_distribution),
                horizontalPadding = DS.Spacing.none,
            ) {
                StatsDonutChart(
                    segments = segments,
                    centerLabel = "Anime",
                )
            }
        }

        if (state.overview.topGenres.isNotEmpty()) {
            item(key = "top_genres") {
                SectionCard(
                    title = stringResource(TLMR.strings.stats_top_genres_themes),
                    horizontalPadding = DS.Spacing.none,
                ) {
                    TopGenresWidget(
                        genres = state.overview.topGenres,
                        barColor = MaterialTheme.colorScheme.primary,
                        maxItems = 8,
                    )
                }
            }
        }

        if (state.overview.topStudios.isNotEmpty()) {
            item(key = "top_studios") {
                SectionCard(
                    title = stringResource(TLMR.strings.stats_top_studios),
                    horizontalPadding = DS.Spacing.none,
                ) {
                    TopGenresWidget(
                        genres = state.overview.topStudios,
                        title = stringResource(TLMR.strings.stats_top_studios_short),
                        barColor = MaterialTheme.colorScheme.secondary,
                        maxItems = 5,
                    )
                }
            }
        }

        if (state.trackers.trackerSiteStats.isNotEmpty()) {
            item(key = "multi_trackers") {
                SectionCard(
                    titleRes = MR.strings.pref_category_tracking,
                    horizontalPadding = DS.Spacing.none,
                ) {
                    MultiTrackerStatsCard(trackerStats = state.trackers.trackerSiteStats)
                }
            }
        }

        item(key = "score_distribution") {
            SectionCard(
                title = stringResource(TLMR.strings.stats_score_distribution),
                horizontalPadding = DS.Spacing.none,
            ) {
                ScoreDistributionBarChart(
                    scoreDistribution = state.trackers.scoreDistribution,
                    meanScore = state.trackers.meanScore,
                )
            }
        }
    }
}

@Composable
private fun LazyItemScope.OverviewSection(
    data: StatsData.AnimeOverview,
) {
    val none = stringResource(MR.strings.none)
    val context = LocalContext.current
    val readDurationString = remember(data.totalSeenDuration) {
        data.totalSeenDuration
            .toDuration(DurationUnit.MILLISECONDS)
            .toDurationString(context, fallback = none)
    }
    SectionCard(MR.strings.label_overview_section) {
        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
        ) {
            StatsOverviewItem(
                title = data.libraryAnimeCount.toString(),
                subtitle = stringResource(MR.strings.in_library),
                icon = Icons.Outlined.CollectionsBookmark,
            )
            StatsOverviewItem(
                title = readDurationString,
                subtitle = stringResource(AYMR.strings.label_watched_duration),
                icon = Icons.Outlined.Schedule,
            )
            StatsOverviewItem(
                title = data.completedAnimeCount.toString(),
                subtitle = stringResource(MR.strings.label_completed_titles),
                icon = Icons.Outlined.LocalLibrary,
            )
        }
    }
}

@Composable
private fun LazyItemScope.TitlesStats(
    data: StatsData.AnimeTitles,
) {
    SectionCard(MR.strings.label_titles_section) {
        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
        ) {
            StatsItem(
                title = data.globalUpdateItemCount.toString(),
                subtitle = stringResource(TLMR.strings.stats_titles_with_updates),
            )
            StatsItem(
                title = data.startedAnimeCount.toString(),
                subtitle = stringResource(TLMR.strings.stats_titles_started),
            )
            StatsItem(
                title = data.localAnimeCount.toString(),
                subtitle = stringResource(TLMR.strings.stats_local_files),
            )
        }
    }
}

@Composable
private fun LazyItemScope.EpisodeStats(
    data: StatsData.Episodes,
) {
    SectionCard(AYMR.strings.episodes) {
        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
        ) {
            StatsItem(
                title = data.totalEpisodeCount.toString(),
                subtitle = "Total Episodes",
            )
            StatsItem(
                title = data.readEpisodeCount.toString(),
                subtitle = "Watched Episodes",
            )
            StatsItem(
                title = data.downloadCount.toString(),
                subtitle = stringResource(MR.strings.label_downloaded),
            )
        }
    }
}
