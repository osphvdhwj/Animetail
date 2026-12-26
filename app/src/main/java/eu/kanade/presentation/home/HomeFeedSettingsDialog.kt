package eu.kanade.presentation.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.design.DS
import tachiyomi.presentation.core.design.AppearanceSurfaceCategory
import tachiyomi.presentation.core.design.AppearanceSurfaceCategory
import tachiyomi.presentation.core.design.appearanceSurface
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.components.TabbedDialog
import eu.kanade.presentation.components.TabbedDialogPaddings
import eu.kanade.tachiyomi.ui.home.HeroSource
import eu.kanade.tachiyomi.ui.home.HomeFeedScreenModel
import eu.kanade.tachiyomi.ui.home.HomeMediaFilter
import kotlinx.collections.immutable.persistentListOf
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.CheckboxItem
import tachiyomi.presentation.core.components.HeadingItem
import tachiyomi.presentation.core.i18n.stringResource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import eu.kanade.domain.discover.DiscoverPreferences
import tachiyomi.presentation.core.util.collectAsState
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

/**
 * Control segmentado compacto reutilizable.
 */
@Composable
private fun <T> CompactSegmentedControl(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = Color.Transparent,
        shape = DS.radiusSmall,
        modifier = modifier
            .fillMaxWidth()
            .appearanceSurface(
                shape = DS.radiusSmall,
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                accentTint = MaterialTheme.colorScheme.primary,
                borderColor = DS.Surface.outline(),
                borderWidth = 0.dp,
                shadowElevation = DS.elevationNone,
                category = AppearanceSurfaceCategory.CONTROL,
            ),
    ) {
        Row(
            modifier = Modifier.padding(2.dp),
            horizontalArrangement = Arrangement.spacedBy(DS.Spacing.xxs),
        ) {
            options.forEach { (value, label) ->
                val isSelected = value == selected
                val surfaceColor = if (isSelected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    Color.Transparent
                }
                val textColor = if (isSelected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
                Surface(
                    color = Color.Transparent,
                    shape = DS.radiusSmall,
                    modifier = Modifier
                        .weight(1f)
                        .appearanceSurface(
                            shape = DS.radiusSmall,
                            containerColor = surfaceColor,
                            accentTint = MaterialTheme.colorScheme.primary,
                            borderColor = DS.Surface.outline(),
                            borderWidth = 0.dp,
                            shadowElevation = DS.elevationNone,
                            category = AppearanceSurfaceCategory.CONTROL,
                        )
                        .clickable { onSelect(value) },
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = textColor,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        maxLines = 1,
                        fontSize = DS.TypeScale.compactLabel,
                        modifier = Modifier.padding(vertical = DS.Spacing.compact, horizontal = DS.Spacing.xxs),
                    )
                }
            }
        }
    }
}

/**
 * Diálogo modal para personalizar las opciones y secciones del Feed de Inicio.
 */
@Composable
fun HomeFeedSettingsDialog(
    state: HomeFeedScreenModel.State,
    onToggleSection: (String) -> Unit,
    onSetMediaFilter: (HomeMediaFilter) -> Unit,
    onToggleAutoScrollHero: () -> Unit,
    onSetHeroSource: (HeroSource) -> Unit,
    onSetItemsPerSection: (Int) -> Unit,
    onToggleHideCompleted: () -> Unit,
    onToggleEnableTmdb: () -> Unit,
    onToggleEnableAnilist: () -> Unit,
    onMoveSection: (String, Int) -> Unit = { _, _ -> },
    onDismissRequest: () -> Unit,
) {
    TabbedDialog(
        onDismissRequest = onDismissRequest,
        tabTitles = persistentListOf(
            stringResource(MR.strings.content_filter_title),
            stringResource(MR.strings.show_featured),
            stringResource(MR.strings.visible_sections_title),
        ),
    ) { page ->
        Column(
            modifier = Modifier
                .padding(vertical = TabbedDialogPaddings.Vertical)
                .verticalScroll(rememberScrollState()),
        ) {
            when (page) {
                0 -> ContentFilterTab(
                    state = state,
                    onSetMediaFilter = onSetMediaFilter,
                    onSetItemsPerSection = onSetItemsPerSection,
                    onToggleHideCompleted = onToggleHideCompleted,
                    onToggleEnableTmdb = onToggleEnableTmdb,
                    onToggleEnableAnilist = onToggleEnableAnilist,
                )

                1 -> FeaturedSettingsTab(
                    state = state,
                    onToggleAutoScrollHero = onToggleAutoScrollHero,
                    onSetHeroSource = onSetHeroSource,
                )

                2 -> VisibleSectionsTab(
                    state = state,
                    onToggleSection = onToggleSection,
                    onMoveSection = onMoveSection,
                )
            }
        }
    }
}

@Composable
private fun ContentFilterTab(
    state: HomeFeedScreenModel.State,
    onSetMediaFilter: (HomeMediaFilter) -> Unit,
    onSetItemsPerSection: (Int) -> Unit,
    onToggleHideCompleted: () -> Unit,
    onToggleEnableTmdb: () -> Unit,
    onToggleEnableAnilist: () -> Unit,
) {
    HeadingItem(stringResource(MR.strings.content_filter_title))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DS.Spacing.lg, vertical = DS.Spacing.compact),
    ) {
        CompactSegmentedControl(
            options = listOf(
                HomeMediaFilter.ALL to stringResource(MR.strings.home_media_filter_all),
                HomeMediaFilter.VIDEO_ONLY to stringResource(MR.strings.home_media_filter_video),
                HomeMediaFilter.MANGA_ONLY to stringResource(MR.strings.home_media_filter_manga),
            ),
            selected = state.mediaFilter,
            onSelect = onSetMediaFilter,
        )
    }

    HeadingItem(stringResource(MR.strings.items_per_section))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DS.Spacing.lg, vertical = DS.Spacing.compact),
    ) {
        CompactSegmentedControl(
            options = listOf(
                6 to stringResource(MR.strings.items_count_format, 6),
                12 to stringResource(MR.strings.items_count_format, 12),
                24 to stringResource(MR.strings.items_count_format, 24),
            ),
            selected = state.itemsPerSection,
            onSelect = onSetItemsPerSection,
        )
    }

    HeadingItem(stringResource(MR.strings.additional_filters_title))
    CheckboxItem(
        label = stringResource(MR.strings.hide_completed_recommended),
        checked = state.hideCompletedInRecommended,
        onClick = onToggleHideCompleted,
    )
    CheckboxItem(
        label = stringResource(MR.strings.home_enable_tmdb),
        checked = state.enableTmdb,
        onClick = onToggleEnableTmdb,
    )
    CheckboxItem(
        label = stringResource(MR.strings.home_enable_anilist),
        checked = state.enableAnilist,
        onClick = onToggleEnableAnilist,
    )
}

@Composable
private fun FeaturedSettingsTab(
    state: HomeFeedScreenModel.State,
    onToggleAutoScrollHero: () -> Unit,
    onSetHeroSource: (HeroSource) -> Unit,
) {
    val discoverPrefs = remember { Injekt.get<DiscoverPreferences>() }
    val bothSidesDismiss by discoverPrefs.swipeBothSidesDismiss().collectAsState()

    HeadingItem(stringResource(MR.strings.show_featured))
    CheckboxItem(
        label = stringResource(MR.strings.auto_scroll_hero),
        checked = state.autoScrollHero,
        onClick = onToggleAutoScrollHero,
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DS.Spacing.lg, vertical = DS.Spacing.compact),
    ) {
        CompactSegmentedControl(
            options = listOf(
                HeroSource.BOTH to stringResource(MR.strings.hero_source_both),
                HeroSource.LIBRARY_ONLY to stringResource(MR.strings.hero_source_library),
            ),
            selected = state.heroSource,
            onSelect = onSetHeroSource,
        )
    }

    HeadingItem("Card Swipe Deck")
    CheckboxItem(
        label = "Swipe Right & Left Both Dismiss Cards",
        checked = bothSidesDismiss,
        onClick = { discoverPrefs.swipeBothSidesDismiss().set(!bothSidesDismiss) },
    )
}

@Composable
private fun VisibleSectionsTab(
    state: HomeFeedScreenModel.State,
    onToggleSection: (String) -> Unit,
    onMoveSection: (String, Int) -> Unit,
) {
    HeadingItem(stringResource(MR.strings.visible_sections_title))
    val sections = state.sectionOrder
    sections.forEachIndexed { index, key ->
        val (label, checked) = when (key) {
            "featured" -> stringResource(MR.strings.show_featured) to state.showFeatured
            "continue" -> stringResource(MR.strings.show_continue) to state.showContinue
            "airing_today" -> stringResource(TLMR.strings.home_feed_airing_today) to state.showAiringToday
            "because_you_watched" -> stringResource(MR.strings.show_because_you_watched) to state.showBecauseYouWatched
            "recommended" -> stringResource(MR.strings.show_recommended) to state.showRecommended
            "popular_movies" -> stringResource(MR.strings.label_popular_movies) to state.showPopularMovies
            "popular_series" -> stringResource(MR.strings.label_popular_series) to state.showPopularSeries
            "popular_anime" -> stringResource(MR.strings.show_popular_anime) to state.showPopularAnime
            else -> stringResource(MR.strings.show_popular_manga) to state.showPopularManga
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                CheckboxItem(
                    label = label,
                    checked = checked,
                    onClick = { onToggleSection(key) },
                )
            }
            IconButton(
                onClick = { onMoveSection(key, -1) },
                enabled = index > 0,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowUpward,
                    contentDescription = "Move up",
                )
            }
            IconButton(
                onClick = { onMoveSection(key, 1) },
                enabled = index < sections.lastIndex,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowDownward,
                    contentDescription = "Move down",
                )
            }
        }
    }
}
