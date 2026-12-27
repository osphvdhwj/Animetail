package eu.kanade.presentation.browse.anime

import androidx.compose.runtime.saveable.rememberSaveable

import androidx.compose.material.icons.Icons

import androidx.compose.foundation.clickable
import eu.kanade.presentation.design.bouncyClickable

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import eu.kanade.domain.source.service.BrowseSourceKind
import eu.kanade.domain.source.service.browseSourceSectionKey
import eu.kanade.domain.source.service.matchesBrowseSourceSearch
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.browse.anime.components.BaseAnimeSourceItem
import eu.kanade.tachiyomi.ui.browse.anime.source.AnimeSourcesViewModel
import eu.kanade.tachiyomi.ui.browse.anime.source.browse.BrowseAnimeSourceViewModel.Listing
import eu.kanade.tachiyomi.util.system.LocaleHelper
import kotlinx.collections.immutable.ImmutableList
import tachiyomi.domain.source.anime.model.AnimeSource
import tachiyomi.domain.source.anime.model.Pin
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.LabeledCheckbox
import tachiyomi.presentation.core.components.ScrollbarLazyColumn
import tachiyomi.presentation.core.components.material.SECONDARY_ALPHA
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.components.material.topSmallPaddingValues
import tachiyomi.presentation.core.i18n.stringResource
import eu.kanade.presentation.browse.DownloadsSourceItem
import eu.kanade.presentation.browse.components.BrowseSourcesControls
import tachiyomi.presentation.core.screens.EmptyScreen
import tachiyomi.presentation.core.screens.LoadingScreen
import tachiyomi.presentation.core.theme.header
import tachiyomi.presentation.core.util.plus
import eu.kanade.presentation.browse.components.EmptySourcesDiscoveryCard
import tachiyomi.source.local.entries.anime.LocalAnimeSource

@Composable
fun AnimeSourcesScreen(
    state: AnimeSourcesViewModel.State,
    contentPadding: PaddingValues,
    onClickItem: (AnimeSource, Listing) -> Unit,
    onClickDownloads: () -> Unit,
    onClickPin: (AnimeSource) -> Unit,
    onLongClickItem: (AnimeSource) -> Unit,
    onGlobalSearchClick: (() -> Unit)? = null,
    onExtensionsClick: (() -> Unit)? = null,
    onWebPortalsClick: (() -> Unit)? = null,
    onFeedClick: (() -> Unit)? = null,
    onMigrateClick: (() -> Unit)? = null,
    onFilterClick: (() -> Unit)? = null,
    onSortChange: (eu.kanade.domain.source.service.SourcePreferences.BrowseSourceSort) -> Unit = {},
    onToggleCollapsedSection: (String) -> Unit = {},
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current
    when {
        state.isLoading -> LoadingScreen(Modifier.padding(contentPadding))

        state.isEmpty -> Column(Modifier.padding(contentPadding + topSmallPaddingValues)) {
            DownloadsSourceItem(onClick = onClickDownloads)
            EmptySourcesDiscoveryCard(
                isAnime = true,
                onInstallExtensionsClick = onExtensionsClick ?: {},
                modifier = Modifier.weight(1f),
            )
        }

        else -> {
            val filtered = androidx.compose.runtime.remember(state.items, searchQuery, state.collapsedSections, context) {
                val result = mutableListOf<AnimeSourceUiModel>()
                val counts = mutableMapOf<String, Int>()
                var currentHeader: AnimeSourceUiModel.Header? = null
                val matchingItems = mutableListOf<AnimeSourceUiModel.Item>()
                fun flushSection() {
                    val section = currentHeader ?: return
                    if (matchingItems.isNotEmpty()) {
                        val key = sourceSectionKey(section)
                        counts[key] = matchingItems.size
                        result += section
                        if (key !in state.collapsedSections) result += matchingItems
                    }
                    matchingItems.clear()
                }
                state.items.forEach { entry ->
                    when (entry) {
                        AnimeSourceUiModel.Downloads -> {
                            flushSection()
                            currentHeader = null
                            result += entry
                        }
                        is AnimeSourceUiModel.Header -> {
                            flushSection()
                            currentHeader = entry
                        }
                        is AnimeSourceUiModel.Item -> {
                            val displayLanguage = LocaleHelper.getSourceDisplayName(entry.source.lang, context)
                            if (
                                matchesBrowseSourceSearch(
                                    query = searchQuery,
                                    name = entry.source.name,
                                    language = entry.source.lang,
                                    displayLanguage = displayLanguage,
                                )
                            ) matchingItems += entry
                        }
                    }
                }
                flushSection()
                result to counts
            }
            ScrollbarLazyColumn(
                contentPadding = contentPadding + topSmallPaddingValues + PaddingValues(bottom = DS.navIslandBottomClearance),
            ) {
                item(key = "browse-source-controls") {
                    BrowseSourcesControls(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        onSortChange = onSortChange,
                    )
                }
                if (filtered.first.none { it is AnimeSourceUiModel.Item }) {
                    item(key = "browse-source-no-match") {
                        Text(
                            text = stringResource(MR.strings.browse_source_no_match),
                            modifier = Modifier.padding(horizontal = DS.Spacing.lg, vertical = DS.Spacing.xl),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(
                        items = filtered.first,
                        contentType = {
                            when (it) {
                                AnimeSourceUiModel.Downloads -> "downloads"
                                is AnimeSourceUiModel.Header -> "header"
                                is AnimeSourceUiModel.Item -> "item"
                            }
                        },
                        key = {
                            when (it) {
                                AnimeSourceUiModel.Downloads -> "downloads"
                                is AnimeSourceUiModel.Header -> "header-${it.hashCode()}"
                                is AnimeSourceUiModel.Item -> "source-${it.source.key()}"
                            }
                        },
                    ) { entry ->
                        when (entry) {
                            AnimeSourceUiModel.Downloads -> DownloadsSourceItem(
                                onClick = onClickDownloads,
                                modifier = Modifier.animateItem(),
                            )
                            is AnimeSourceUiModel.Header -> AnimeSourceHeader(
                                modifier = Modifier.animateItem(),
                                language = entry.language,
                                count = filtered.second[sourceSectionKey(entry)] ?: 0,
                                expanded = sourceSectionKey(entry) !in state.collapsedSections,
                                onClick = { onToggleCollapsedSection(sourceSectionKey(entry)) },
                                isCategory = entry.isCategory,
                            )
                            is AnimeSourceUiModel.Item -> AnimeSourceItem(
                                modifier = Modifier.animateItem(),
                                source = entry.source,
                                showLatest = state.showLatest,
                                showPin = state.showPin,
                                onClickItem = onClickItem,
                                onLongClickItem = onLongClickItem,
                                onClickPin = onClickPin,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimeSourceHeader(
    language: String,
    // SY -->
    isCategory: Boolean,
    // SY <--
    count: Int,
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Row(
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick)
            .padding(start = DS.Spacing.lg, end = DS.Spacing.lg, top = DS.Spacing.md, bottom = DS.Spacing.xs)
            .testTag("anime-source-header-${sourceSectionKey(AnimeSourceUiModel.Header(language, isCategory))}"),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        Text(
            text = "${if (!isCategory) LocaleHelper.getSourceDisplayName(language, context) else language} ($count)",
            modifier = Modifier.weight(1f).testTag(
                "anime-source-header-count-${sourceSectionKey(AnimeSourceUiModel.Header(language, isCategory))}",
            ),
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Icon(
            imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun sourceSectionKey(header: AnimeSourceUiModel.Header): String =
    browseSourceSectionKey(BrowseSourceKind.ANIME, header.language, header.isCategory)

@Composable
private fun AnimeSourceItem(
    source: AnimeSource,
    // SY -->
    showLatest: Boolean,
    showPin: Boolean,
    // SY <--
    onClickItem: (AnimeSource, Listing) -> Unit,
    onLongClickItem: (AnimeSource) -> Unit,
    onClickPin: (AnimeSource) -> Unit,
    modifier: Modifier = Modifier,
) {
    BaseAnimeSourceItem(
        modifier = modifier,
        source = source,
        onClickItem = { onClickItem(source, Listing.Popular) },
        onLongClickItem = { onLongClickItem(source) },
        action = {
            if (source.supportsLatest && showLatest) {
                Surface(
                    shape = DS.radiusPill,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                    modifier = Modifier
                        .padding(end = DS.Spacing.xs)
                        .clip(DS.radiusPill)
                        .clickable { onClickItem(source, Listing.Latest) },
                ) {
                    Text(
                        text = stringResource(MR.strings.latest),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = DS.Spacing.md, vertical = DS.Spacing.compact),
                    )
                }
            }
            // SY -->
            if (showPin) {
                AnimeSourcePinButton(
                    isPinned = Pin.Pinned in source.pin,
                    onClick = { onClickPin(source) },
                )
            }
            // SY <--
        },
    )
}

@Composable
private fun AnimeSourcePinButton(
    isPinned: Boolean,
    onClick: () -> Unit,
) {
    val icon = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin
    val tint = MaterialTheme.colorScheme.onSurfaceVariant
    val description = if (isPinned) MR.strings.action_unpin else MR.strings.action_pin
    IconButton(onClick = onClick) {
        Icon(
            imageVector = icon,
            tint = tint,
            contentDescription = stringResource(description),
        )
    }
}

@Composable
fun AnimeSourceOptionsDialog(
    source: AnimeSource,
    onClickPin: () -> Unit,
    onClickDisable: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        title = {
            Text(text = source.visualName)
        },
        text = {
            Column {
                val textId = if (Pin.Pinned in source.pin) MR.strings.action_unpin else MR.strings.action_pin
                Text(
                    text = stringResource(textId),
                    modifier = Modifier
                        .bouncyClickable(onClick = onClickPin)
                        .fillMaxWidth()
                        .padding(vertical = DS.Spacing.lg),
                )
                if (source.id != LocalAnimeSource.ID) {
                    Text(
                        text = stringResource(MR.strings.action_disable),
                        modifier = Modifier
                            .bouncyClickable(onClick = onClickDisable)
                            .fillMaxWidth()
                            .padding(vertical = DS.Spacing.lg),
                    )
                }
            }
        },
        onDismissRequest = onDismiss,
        confirmButton = {},
    )
}

sealed interface AnimeSourceUiModel {
    data object Downloads : AnimeSourceUiModel
    data class Item(val source: AnimeSource) : AnimeSourceUiModel
    data class Header(val language: String, val isCategory: Boolean) : AnimeSourceUiModel
}

// SY -->
@Composable
fun SourceCategoriesDialog(
    source: AnimeSource,
    categories: ImmutableList<String>,
    onClickCategories: (List<String>) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val newCategories = remember(source) {
        mutableStateListOf<String>().also { it += source.categories }
    }
    AlertDialog(
        title = {
            Text(text = source.visualName)
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                categories.forEach { category ->
                    LabeledCheckbox(
                        label = category,
                        checked = category in newCategories,
                        onCheckedChange = {
                            if (it) {
                                newCategories += category
                            } else {
                                newCategories -= category
                            }
                        },
                    )
                }
            }
        },
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(onClick = { onClickCategories(newCategories.toList()) }) {
                Text(text = stringResource(MR.strings.action_ok))
            }
        },
    )
}
// SY <--
