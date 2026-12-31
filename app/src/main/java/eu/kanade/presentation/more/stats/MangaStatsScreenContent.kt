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
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.SectionCard
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.plus
import kotlin.time.DurationUnit
import kotlin.time.toDuration

@Composable
fun MangaStatsScreenContent(
    state: StatsScreenState.SuccessManga,
    paddingValues: PaddingValues,
) {
    val statListState = rememberLazyListState()

    LazyColumn(
        state = statListState,
        contentPadding = paddingValues + PaddingValues(horizontal = DS.Spacing.lg, vertical = DS.Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
    ) {
        item(key = "manga_scope") {
            Text(
                text = stringResource(TLMR.strings.stats_all_time),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item(key = "manga_overview") { OverviewSection(state.overview) }
        item(key = "manga_titles_stats") { TitlesStats(state.titles) }
        item(key = "manga_chapters_stats") { ChapterStats(state.chapters) }

        item(key = "manga_status_donut") {
            val segments = listOf(
                DonutSegment("Reading", state.overview.readingCount, Color(0xFF6366F1)),
                DonutSegment("Completed", state.overview.completedMangaCount, Color(0xFF10B981)),
                DonutSegment("Plan to Read", state.overview.planToReadCount, Color(0xFF8B5CF6)),
                DonutSegment("On Hold", state.overview.onHoldCount, Color(0xFFF59E0B)),
                DonutSegment("Dropped", state.overview.droppedCount, Color(0xFFEF4444)),
            ).filter { it.count > 0 || state.overview.libraryMangaCount == 0 }

            SectionCard(
                title = stringResource(TLMR.strings.stats_status_distribution),
                horizontalPadding = DS.Spacing.none,
            ) {
                StatsDonutChart(
                    segments = segments,
                    centerLabel = "Manga",
                )
            }
        }

        if (state.overview.topGenres.isNotEmpty()) {
            item(key = "manga_top_genres") {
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

        if (state.overview.topAuthors.isNotEmpty()) {
            item(key = "manga_top_authors") {
                SectionCard(
                    title = "Top Authors & Creators",
                    horizontalPadding = DS.Spacing.none,
                ) {
                    TopGenresWidget(
                        genres = state.overview.topAuthors,
                        title = "Top Authors",
                        barColor = MaterialTheme.colorScheme.secondary,
                        maxItems = 5,
                    )
                }
            }
        }

        if (state.trackers.trackerSiteStats.isNotEmpty()) {
            item(key = "manga_multi_trackers") {
                SectionCard(
                    titleRes = MR.strings.pref_category_tracking,
                    horizontalPadding = DS.Spacing.none,
                ) {
                    MultiTrackerStatsCard(trackerStats = state.trackers.trackerSiteStats)
                }
            }
        }

        item(key = "manga_score_distribution") {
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
    data: StatsData.MangaOverview,
) {
    val none = stringResource(MR.strings.none)
    val context = LocalContext.current
    val readDurationString = remember(data.totalReadDuration) {
        data.totalReadDuration
            .toDuration(DurationUnit.MILLISECONDS)
            .toDurationString(context, fallback = none)
    }
    SectionCard(MR.strings.label_overview_section) {
        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
        ) {
            StatsOverviewItem(
                title = data.libraryMangaCount.toString(),
                subtitle = stringResource(MR.strings.in_library),
                icon = Icons.Outlined.CollectionsBookmark,
            )
            StatsOverviewItem(
                title = readDurationString,
                subtitle = stringResource(MR.strings.label_read_duration),
                icon = Icons.Outlined.Schedule,
            )
            StatsOverviewItem(
                title = data.completedMangaCount.toString(),
                subtitle = stringResource(MR.strings.label_completed_titles),
                icon = Icons.Outlined.LocalLibrary,
            )
        }
    }
}

@Composable
private fun LazyItemScope.TitlesStats(
    data: StatsData.MangaTitles,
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
                title = data.startedMangaCount.toString(),
                subtitle = stringResource(TLMR.strings.stats_titles_started),
            )
            StatsItem(
                title = data.localMangaCount.toString(),
                subtitle = stringResource(TLMR.strings.stats_local_files),
            )
        }
    }
}

@Composable
private fun LazyItemScope.ChapterStats(
    data: StatsData.Chapters,
) {
    SectionCard(MR.strings.chapters) {
        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
        ) {
            StatsItem(
                title = data.totalChapterCount.toString(),
                subtitle = "Total Chapters",
            )
            StatsItem(
                title = data.readChapterCount.toString(),
                subtitle = "Read Chapters",
            )
            StatsItem(
                title = data.downloadCount.toString(),
                subtitle = stringResource(MR.strings.label_downloaded),
            )
        }
    }
}