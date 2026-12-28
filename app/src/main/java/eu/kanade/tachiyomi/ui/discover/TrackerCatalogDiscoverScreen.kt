package eu.kanade.tachiyomi.ui.discover

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import eu.kanade.presentation.design.DS
import eu.kanade.tachiyomi.data.discover.tracking.TrackerCatalogItem
import eu.kanade.tachiyomi.data.discover.tracking.TrackerProviderCapabilities
import eu.kanade.tachiyomi.data.discover.tracking.trackerCatalogUiPolicy

/** Provider-scoped catalogue UI. Search and add lifecycles remain ScreenModel-owned. */
@Composable
internal fun TrackerCatalogDiscoverScreen(
    capability: TrackerProviderCapabilities,
    linkedIds: Set<Long>,
    isManga: Boolean,
    searchState: CatalogSearchState,
    addState: CatalogAddState,
    onQueryChange: (Long, String, Boolean) -> Unit,
    onAdd: suspend (Long, TrackerCatalogItem, Boolean) -> Unit,
    onClearAddState: () -> Unit,
    onManageAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable(capability.trackerId, isManga) { mutableStateOf("") }
    var selected by remember { mutableStateOf<TrackerCatalogItem?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(capability.trackerId, isManga) {
        onQueryChange(capability.trackerId, "", isManga)
        onClearAddState()
    }
    LaunchedEffect(query, capability.trackerId, isManga) {
        onQueryChange(capability.trackerId, query, isManga)
    }
    LaunchedEffect(addState) {
        when (addState) {
            CatalogAddState.AlreadyTracked -> {
                snackbar.showSnackbar("This title is already tracked.")
                onClearAddState()
            }
            is CatalogAddState.Success -> {
                snackbar.showSnackbar("Added to ${capability.name}.")
                selected = null
                onClearAddState()
            }
            is CatalogAddState.Error -> {
                snackbar.showSnackbar(addState.message)
                onClearAddState()
            }
            else -> Unit
        }
    }

    val canSearch = trackerCatalogUiPolicy(capability, alreadyLinked = false, isManga = isManga).showSearch
    val currentSearch = searchState.takeIf {
        it.trackerId == capability.trackerId && it.isManga == isManga && it.query == query
    }
    val results = currentSearch?.results.orEmpty()

    Column(modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = DS.Spacing.screenHorizontal, vertical = DS.Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(DS.Spacing.xs),
        ) {
            Text(
                if (isManga) "Discover manga on ${capability.name}" else "Discover anime on ${capability.name}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            if (!canSearch) {
                Text(
                    "Catalogue search is not exposed for this media type by this provider's tracker adapter.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    "Searches this provider's own catalogue. Results are not substituted from another service.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Search catalogue") },
                    trailingIcon = {
                        if (query.isNotBlank()) TextButton(onClick = { query = "" }) { Text("Clear") }
                    },
                )
                currentSearch?.error?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        }

        if (canSearch) {
            when {
                currentSearch?.isLoading == true -> Text(
                    "Searching ${capability.name}…",
                    modifier = Modifier.padding(horizontal = DS.Spacing.screenHorizontal, vertical = DS.Spacing.sm),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                query.isBlank() -> Text(
                    "Search the provider catalogue to discover titles.",
                    modifier = Modifier.padding(horizontal = DS.Spacing.screenHorizontal, vertical = DS.Spacing.sm),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                currentSearch?.error == null && results.isEmpty() -> Text(
                    "No catalogue results. Try another title.",
                    modifier = Modifier.padding(horizontal = DS.Spacing.screenHorizontal, vertical = DS.Spacing.sm),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                results.isNotEmpty() -> LazyColumn(
                    Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = DS.Spacing.screenHorizontal, vertical = DS.Spacing.xs),
                ) {
                    items(results, key = { it.remoteId }) { item ->
                        Column(
                            Modifier.fillMaxWidth().clickable { selected = item }.padding(vertical = DS.Spacing.sm),
                            verticalArrangement = Arrangement.spacedBy(DS.Spacing.xxs),
                        ) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    item.title,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 2,
                                )
                                Text(
                                    if (item.remoteId in linkedIds) "In library" else "Details",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            val metadata = listOfNotNull(
                                item.publishingType.takeIf { it.isNotBlank() },
                                item.publishingStatus.takeIf { it.isNotBlank() },
                                item.totalUnits.takeIf { it > 0L }?.let { "$it ${if (isManga) "chapters" else "episodes"}" },
                                item.startDate.takeIf { it.isNotBlank() },
                            ).joinToString(" · ")
                            if (metadata.isNotBlank()) Text(metadata, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (item.summary.isNotBlank()) Text(item.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }
                }
            }
        }
        SnackbarHost(hostState = snackbar, modifier = Modifier.fillMaxWidth())
    }

    selected?.let { item ->
        val alreadyLinked = item.remoteId in linkedIds
        val policy = trackerCatalogUiPolicy(capability, alreadyLinked, isManga)
        AlertDialog(
            onDismissRequest = {
                if (addState != CatalogAddState.Loading) {
                    selected = null
                    onClearAddState()
                }
            },
            title = { Text(item.title, maxLines = 2) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(DS.Spacing.xs)) {
                    Text((if (isManga) "Manga" else "Anime") + " · ${capability.name}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (item.summary.isNotBlank()) Text(item.summary, style = MaterialTheme.typography.bodyMedium)
                    val credits = (item.authors + item.artists).distinct()
                    if (credits.isNotEmpty()) Text("By " + credits.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
                    val metadata = listOfNotNull(
                        item.publishingType.takeIf { it.isNotBlank() },
                        item.publishingStatus.takeIf { it.isNotBlank() },
                        item.totalUnits.takeIf { it > 0L }?.let { "$it ${if (isManga) "chapters" else "episodes"}" },
                        item.startDate.takeIf { it.isNotBlank() },
                    ).joinToString(" · ")
                    if (metadata.isNotBlank()) Text(metadata, style = MaterialTheme.typography.bodySmall)
                    if (alreadyLinked) Text("This title is already linked to this provider account.", color = MaterialTheme.colorScheme.primary)
                    if (policy.showAddUnavailable) Text(
                        "This provider supports catalogue search but does not expose an account add action.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (policy.showConnectAccount) Text("Connect your ${capability.name} account before adding this title.", style = MaterialTheme.typography.bodySmall)
                    (addState as? CatalogAddState.Error)?.let {
                        Text(it.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                when {
                    alreadyLinked -> TextButton(onClick = { selected = null }) { Text("In library") }
                    policy.showAddUnavailable -> Text("Add unavailable", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    policy.showConnectAccount -> TextButton(onClick = onManageAccount) { Text("Connect account") }
                    policy.canAdd -> Button(
                        onClick = {
                            scope.launch { onAdd(capability.trackerId, item, isManga) }
                        },
                        enabled = addState != CatalogAddState.Loading,
                    ) { Text(if (addState == CatalogAddState.Loading) "Adding…" else "Add to ${capability.name}") }
                }
            },
            dismissButton = {
                TextButton(onClick = { if (addState != CatalogAddState.Loading) selected = null }) { Text("Close") }
            },
        )
    }
}
