package eu.kanade.presentation.browse.manga

import eu.kanade.presentation.design.appearanceSurface
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.ArrowRight
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import tachiyomi.presentation.core.components.AppIconButton
import androidx.compose.material3.MaterialTheme
import tachiyomi.presentation.core.components.material.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.browse.GlobalSearchErrorResultItem
import eu.kanade.presentation.browse.GlobalSearchLoadingResultItem
import eu.kanade.presentation.browse.GlobalSearchResultItem
import eu.kanade.presentation.browse.manga.components.GlobalMangaSearchCardRow
import eu.kanade.presentation.browse.manga.components.GlobalMangaSearchToolbar
import eu.kanade.presentation.design.DS
import eu.kanade.tachiyomi.source.CatalogueSource
import eu.kanade.tachiyomi.ui.browse.manga.source.globalsearch.MangaSearchItemResult
import eu.kanade.tachiyomi.ui.browse.manga.source.globalsearch.MangaSearchViewModel
import eu.kanade.tachiyomi.ui.browse.manga.source.globalsearch.MangaSourceFilter
import eu.kanade.tachiyomi.util.system.LocaleHelper
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.ListGroupHeader
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.LoadingScreen
import tachiyomi.presentation.core.util.plus

@Composable
fun GlobalMangaSearchScreen(
    state: MangaSearchViewModel.State,
    navigateUp: () -> Unit,
    onChangeSearchQuery: (String?) -> Unit,
    onSearch: (String) -> Unit,
    onChangeSearchFilter: (MangaSourceFilter) -> Unit,
    onToggleResults: () -> Unit,
    getManga: @Composable (Manga) -> State<Manga>,
    onClickSource: (CatalogueSource) -> Unit,
    onClickItem: (Manga) -> Unit,
    onLongClickItem: (Manga) -> Unit,
    recentQueries: List<String> = emptyList(),
    onClickRecentQuery: (String) -> Unit = {},
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    Scaffold(
        topBar = { scrollBehavior ->
            GlobalMangaSearchToolbar(
                searchQuery = state.searchQuery ?: "",
                progress = state.progress,
                total = state.total,
                navigateUp = navigateUp,
                onChangeSearchQuery = { query ->
                    // Keep Global Search in active input mode instead of showing a blank toolbar;
                    // if no search has been executed yet, closing search exits cleanly.
                    if (query == null && state.items.isEmpty()) {
                        navigateUp()
                    } else {
                        onChangeSearchQuery(query)
                    }
                },
                onSearch = onSearch,
                sourceFilter = state.sourceFilter,
                onChangeSearchFilter = onChangeSearchFilter,
                onlyShowHasResults = state.onlyShowHasResults,
                onToggleResults = onToggleResults,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { paddingValues ->
        when {
            state.items.isEmpty() -> {
                if (recentQueries.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        ListGroupHeader(text = stringResource(TLMR.strings.recent_searches))
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = DS.Spacing.lg),
                            horizontalArrangement = Arrangement.spacedBy(DS.Spacing.sm),
                            verticalArrangement = Arrangement.spacedBy(DS.Spacing.xs),
                        ) {
                            recentQueries.forEach { query ->
                                AssistChip(
                                    onClick = {
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                        onClickRecentQuery(query)
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.History,
                                            contentDescription = null,
                                            modifier = Modifier.size(AssistChipDefaults.IconSize),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = query,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                )
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues)
                            .padding(horizontal = DS.Spacing.xxl),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.TravelExplore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                                modifier = Modifier.size(DS.Size.controlLarge),
                            )
                            Spacer(modifier = Modifier.height(DS.Spacing.md))
                            Text(
                                text = stringResource(MR.strings.action_global_search),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.height(DS.Spacing.xs))
                            Text(
                                text = stringResource(MR.strings.action_search_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            state.filteredItems.isEmpty() -> {
                if (state.progress < state.total) {
                    LoadingScreen(modifier = Modifier.padding(paddingValues))
                } else {
                    EmptyScreen(
                        stringRes = MR.strings.no_results_found,
                        modifier = Modifier.padding(paddingValues),
                    )
                }
            }

            else -> {
                GlobalSearchContent(
                    items = state.filteredItems,
                    contentPadding = paddingValues + PaddingValues(bottom = DS.Spacing.lg),
                    getManga = getManga,
                    onClickSource = onClickSource,
                    onClickItem = onClickItem,
                    onLongClickItem = onLongClickItem,
                )
            }
        }
    }
}

@Composable
internal fun GlobalSearchContent(
    items: Map<CatalogueSource, MangaSearchItemResult>,
    contentPadding: PaddingValues,
    getManga: @Composable (Manga) -> State<Manga>,
    onClickSource: (CatalogueSource) -> Unit,
    onClickItem: (Manga) -> Unit,
    onLongClickItem: (Manga) -> Unit,
    fromSourceId: Long? = null,
) {
    LazyColumn(
        contentPadding = contentPadding,
    ) {
        items.forEach { (source, result) ->
            val isOriginSource = fromSourceId != null && source.id == fromSourceId
            item(
                key = source.id,
                contentType = if (isOriginSource) "origin_source" else "search_source",
            ) {
                if (isOriginSource) {
                    Surface(
                        shape = DS.radiusCard,
                        color = Color.Transparent,
                        modifier = Modifier
                            .appearanceSurface(
                                shape = DS.radiusCard,
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                                accentTint = MaterialTheme.colorScheme.primary,
                                borderColor = DS.Surface.outline(),
                                borderWidth = DS.strokeHairline,
                                shadowElevation = DS.elevationNone,
                            )
                            .animateItem()
                            .padding(horizontal = DS.Spacing.sm, vertical = DS.Spacing.xs),
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onClickSource(source) }
                                    .padding(
                                        start = DS.Spacing.sm,
                                        end = DS.Spacing.xs,
                                        top = DS.Spacing.xs,
                                        bottom = DS.Spacing.xs,
                                    ),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Surface(
                                        shape = DS.radiusPill,
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = DS.Spacing.pillHorizontal, vertical = DS.Spacing.pillVertical),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(DS.Spacing.xxs),
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowRight,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(DS.Size.iconSmall),
                                            )
                                            Text(
                                                text = source.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    Text(
                                        text = LocaleHelper.getLocalizedDisplayName(source.lang),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(start = DS.Spacing.sm, top = DS.Spacing.xxs),
                                    )
                                }
                                AppIconButton(onClick = { onClickSource(source) }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                        contentDescription = null,
                                    )
                                }
                            }
                            GlobalSearchMangaResultBody(
                                result = result,
                                getManga = getManga,
                                onClickItem = onClickItem,
                                onLongClickItem = onLongClickItem,
                            )
                        }
                    }
                } else {
                    GlobalSearchResultItem(
                        title = source.name,
                        subtitle = LocaleHelper.getLocalizedDisplayName(source.lang),
                        onClick = { onClickSource(source) },
                        modifier = Modifier.animateItem(),
                    ) {
                        GlobalSearchMangaResultBody(
                            result = result,
                            getManga = getManga,
                            onClickItem = onClickItem,
                            onLongClickItem = onLongClickItem,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlobalSearchMangaResultBody(
    result: MangaSearchItemResult,
    getManga: @Composable (Manga) -> State<Manga>,
    onClickItem: (Manga) -> Unit,
    onLongClickItem: (Manga) -> Unit,
) {
    when (result) {
        MangaSearchItemResult.Loading -> {
            GlobalSearchLoadingResultItem()
        }

        is MangaSearchItemResult.Success -> {
            GlobalMangaSearchCardRow(
                titles = result.result,
                getManga = getManga,
                onClick = onClickItem,
                onLongClick = onLongClickItem,
            )
        }

        is MangaSearchItemResult.Error -> {
            GlobalSearchErrorResultItem(message = result.throwable.message)
        }
    }
}
