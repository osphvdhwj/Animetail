package eu.kanade.presentation.browse.manga

import androidx.compose.runtime.saveable.rememberSaveable

import androidx.compose.material.icons.Icons

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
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
import eu.kanade.presentation.browse.manga.components.BaseMangaSourceItem
import eu.kanade.presentation.design.bouncyClickable
import eu.kanade.tachiyomi.ui.browse.manga.source.MangaSourcesViewModel
import eu.kanade.tachiyomi.ui.browse.manga.source.browse.BrowseMangaSourceViewModel.Listing
import eu.kanade.tachiyomi.util.system.LocaleHelper
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.PushPin
import mihon.icons.materialsymbols.roundedfilled.PushPin
import tachiyomi.domain.source.manga.model.Pin
import tachiyomi.domain.source.manga.model.Source
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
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
import tachiyomi.source.local.entries.manga.LocalMangaSource

import eu.kanade.presentation.browse.components.EmptySourcesDiscoveryCard

@Composable
fun MangaSourcesScreen(
    state: MangaSourcesViewModel.State,
    contentPadding: PaddingValues,
    onClickItem: (Source, Listing) -> Unit,
    onClickDownloads: () -> Unit,
    onClickPin: (Source) -> Unit,
    onLongClickItem: (Source) -> Unit,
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
                isAnime = false,
                onInstallExtensionsClick = onExtensionsClick ?: {},
                modifier = Modifier.weight(1f),
            )
        }

        else -> {
            val filtered = androidx.compose.runtime.remember(state.items, searchQuery, state.collapsedSections, context) {
                val result = mutableListOf<MangaSourceUiModel>()
                val counts = mutableMapOf<String, Int>()
                var currentHeader: MangaSourceUiModel.Header? = null
                val matchingItems = mutableListOf<MangaSourceUiModel.Item>()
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
                        MangaSourceUiModel.Downloads -> {
                            flushSection()
                            currentHeader = null
                            result += entry
                        }
                        is MangaSourceUiModel.Header -> {
                            flushSection()
                            currentHeader = entry
                        }
                        is MangaSourceUiModel.Item -> {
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
                if (filtered.first.none { it is MangaSourceUiModel.Item }) {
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
                                MangaSourceUiModel.Downloads -> "downloads"
                                is MangaSourceUiModel.Header -> "header"
                                is MangaSourceUiModel.Item -> "item"
                            }
                        },
                        key = {
                            when (it) {
                                MangaSourceUiModel.Downloads -> "downloads"
                                is MangaSourceUiModel.Header -> "header-${it.hashCode()}"
                                is MangaSourceUiModel.Item -> "source-${it.source.key()}"
                            }
                        },
                    ) { entry ->
                        when (entry) {
                            MangaSourceUiModel.Downloads -> DownloadsSourceItem(
                                onClick = onClickDownloads,
                                modifier = Modifier.animateItem(),
                            )
                            is MangaSourceUiModel.Header -> SourceHeader(
                                modifier = Modifier.animateItem(),
                                language = entry.language,
                                count = filtered.second[sourceSectionKey(entry)] ?: 0,
                                expanded = sourceSectionKey(entry) !in state.collapsedSections,
                                onClick = { onToggleCollapsedSection(sourceSectionKey(entry)) },
                                
                            )
                            is MangaSourceUiModel.Item -> SourceItem(
                                modifier = Modifier.animateItem(),
                                source = entry.source,
                                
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
private fun SourceHeader(
    language: String,
    count: Int,
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Row(
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick)
            .padding(start = DS.Spacing.lg, end = DS.Spacing.lg, top = DS.Spacing.md, bottom = DS.Spacing.xs)
            .testTag("manga-source-header-${sourceSectionKey(MangaSourceUiModel.Header(language))}"),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        Text(
            text = "${LocaleHelper.getSourceDisplayName(language, context)} ($count)",
            modifier = Modifier.weight(1f).testTag(
                "manga-source-header-count-${sourceSectionKey(MangaSourceUiModel.Header(language))}",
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

private fun sourceSectionKey(header: MangaSourceUiModel.Header): String =
    browseSourceSectionKey(BrowseSourceKind.MANGA, header.language)

@Composable
private fun SourceItem(
    source: Source,
    onClickItem: (Source, Listing) -> Unit,
    onLongClickItem: (Source) -> Unit,
    onClickPin: (Source) -> Unit,
    modifier: Modifier = Modifier,
) {
    BaseMangaSourceItem(
        modifier = modifier,
        source = source,
        onClickItem = { onClickItem(source, Listing.Popular) },
        onLongClickItem = { onLongClickItem(source) },
        action = {
            if (source.supportsLatest) {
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
            SourcePinButton(
                isPinned = Pin.Pinned in source.pin,
                onClick = { onClickPin(source) },
            )
        },
    )
}

@Composable
private fun SourcePinButton(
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
fun MangaSourceOptionsDialog(
    source: Source,
    onClickPin: () -> Unit,
    onClickDisable: () -> Unit,
    // SY -->
    onClickToggleDataSaver: (() -> Unit)?,
    // SY <--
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
                if (source.id != LocalMangaSource.ID) {
                    Text(
                        text = stringResource(MR.strings.action_disable),
                        modifier = Modifier
                            .bouncyClickable(onClick = onClickDisable)
                            .fillMaxWidth()
                            .padding(vertical = DS.Spacing.lg),
                    )
                }
                // SY -->
                if (onClickToggleDataSaver != null) {
                    Text(
                        text = if (source.isExcludedFromDataSaver) {
                            stringResource(AYMR.strings.data_saver_stop_exclude)
                        } else {
                            stringResource(AYMR.strings.data_saver_exclude)
                        },
                        modifier = Modifier
                            .bouncyClickable(onClick = onClickToggleDataSaver)
                            .fillMaxWidth()
                            .padding(vertical = DS.Spacing.lg),
                    )
                }
                // SY <--
            }
        },
        onDismissRequest = onDismiss,
        confirmButton = {},
    )
}

sealed interface MangaSourceUiModel {
    data object Downloads : MangaSourceUiModel
    data class Item(val source: Source) : MangaSourceUiModel
    data class Header(val language: String) : MangaSourceUiModel
}
