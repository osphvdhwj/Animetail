package eu.kanade.tachiyomi.ui.discover

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.data.discover.tracking.LocalTrackerEntry
import eu.kanade.tachiyomi.data.discover.tracking.LocalTrackerSnapshot
import eu.kanade.tachiyomi.data.discover.tracking.TrackerProviderCapabilities
import eu.kanade.tachiyomi.data.discover.tracking.TrackerSyncReport

internal enum class TrackerWorkspacePage(val label: String) {
    OVERVIEW("Overview"),
    LIBRARY("Library"),
    DISCOVER("Discover"),
    SERVICES("Services"),
    SYNC("Sync"),
}

@Composable
internal fun TrackerWorkspaceNavigation(
    selected: TrackerWorkspacePage,
    onSelect: (TrackerWorkspacePage) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TrackerWorkspacePage.entries.forEach { page ->
            FilterChip(
                selected = selected == page,
                onClick = { onSelect(page) },
                label = { Text(page.label) },
            )
        }
    }
}

@Composable
internal fun TrackerOverviewScreen(
    snapshot: LocalTrackerSnapshot,
    capabilities: List<TrackerProviderCapabilities>,
    syncReport: TrackerSyncReport,
    isImporting: Boolean,
    onOpenLibrary: () -> Unit,
    onOpenServices: () -> Unit,
    onOpenSync: () -> Unit,
    onImport: () -> Unit,
    onSync: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val entries = snapshot.entries
    val current = entries.count {
        it.status.equals("CURRENT", true) ||
            it.status.equals("WATCHING", true) ||
            it.status.equals("READING", true)
    }
    val planned = entries.count { it.status.equals("PLANNING", true) }
    val completed = entries.count { it.status.equals("COMPLETED", true) }
    val connected = capabilities.count { it.loggedIn }
    val pending = snapshot.pendingChanges.size

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 8.dp),
    ) {
        item {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("Your tracking", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Anime and manga lists from your connected services, with a local library that stays available offline.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                TrackerMetric("Titles", entries.size.toString(), Modifier.weight(1f))
                TrackerMetric("In progress", current.toString(), Modifier.weight(1f))
                TrackerMetric("Planned", planned.toString(), Modifier.weight(1f))
                TrackerMetric("Completed", completed.toString(), Modifier.weight(1f))
            }
        }
        item { HorizontalDivider() }
        item {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("Sync", style = MaterialTheme.typography.titleMedium)
                Text(
                    "$connected of ${capabilities.size} services connected · $pending pending changes",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onOpenSync) { Text("View queue") }
                    TextButton(onClick = onSync, enabled = pending > 0) { Text("Sync now") }
                }
            }
        }
        item { HorizontalDivider() }
        item {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("Get started", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Import lists from connected accounts or add a title to your offline library.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onImport, enabled = !isImporting) {
                        Text(if (isImporting) "Importing…" else "Import accounts")
                    }
                    TextButton(onClick = onOpenLibrary) { Text("Open library") }
                }
                if (syncReport.importedEntries > 0) {
                    Text(
                        "Last import: ${syncReport.importedEntries} entries added or updated.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (syncReport.failed > 0 && syncReport.providerErrors.isEmpty()) {
                    Text(
                        "${syncReport.failed} provider update(s) failed. They remain in the sync queue.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                syncReport.providerErrors.forEach { (trackerId, error) ->
                    val providerName = capabilities.firstOrNull { it.trackerId == trackerId }?.name
                        ?: if (trackerId == 0L) "Import" else "Service $trackerId"
                    Text(
                        "$providerName: $error",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                }
            }
        }
        item { HorizontalDivider() }
        item {
            androidx.compose.material3.ListItem(
                headlineContent = { Text("Tracking services") },
                supportingContent = {
                    Text("Connect accounts and review which features each service supports.")
                },
                trailingContent = { TextButton(onClick = onOpenServices) { Text("Manage") } },
            )
        }
    }
}

@Composable
private fun TrackerMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(value, style = MaterialTheme.typography.titleLarge)
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun TrackerLibraryScreen(
    snapshot: LocalTrackerSnapshot,
    onAddEntry: (String, String, Long) -> Unit,
    onUpdateEntry: (LocalTrackerEntry, Double, Set<Long>) -> Unit,
    onSaveEntry: (LocalTrackerEntry, String, Double) -> Unit,
    onUpdateDetails: (String, String, List<String>) -> Unit,
    onRemoveEntry: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var selectedStatus by rememberSaveable { mutableStateOf("ALL") }
    var selectedType by rememberSaveable { mutableStateOf("ALL") }
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var editingEntryId by rememberSaveable { mutableStateOf<String?>(null) }
    var showRemoveConfirmation by rememberSaveable { mutableStateOf(false) }
    val statuses = listOf("ALL", "CURRENT", "PLANNING", "COMPLETED", "PAUSED", "DROPPED", "REPEATING")

    Column(modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f)) {
                Text("My library", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    "${snapshot.entries.size} locally saved titles",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Button(onClick = { showAddDialog = true }) { Text("Add title") }
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            label = { Text("Search your library") },
            singleLine = true,
        )
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            statuses.forEach { status ->
                FilterChip(
                    selected = selectedStatus == status,
                    onClick = { selectedStatus = status },
                    label = { Text(status.lowercase().replaceFirstChar { it.uppercase() }) },
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf("ALL", "ANIME", "MANGA", "MOVIE", "TV").forEach { type ->
                FilterChip(
                    selected = selectedType == type,
                    onClick = { selectedType = type },
                    label = { Text(type) },
                )
            }
        }
        val visible = snapshot.entries.filter { entry ->
            (
                query.isBlank() ||
                    entry.title.contains(query, ignoreCase = true) ||
                    entry.tags.any { it.contains(query, true) }
                ) &&
                (selectedStatus == "ALL" || entry.status.equals(selectedStatus, true)) &&
                (selectedType == "ALL" || entry.mediaType.equals(selectedType, true))
        }
        if (visible.isEmpty()) {
            Column(Modifier.fillMaxSize().weight(1f).padding(24.dp), verticalArrangement = Arrangement.Center) {
                Text(
                    if (snapshot.entries.isEmpty()) "Your library is empty" else "No matching titles",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    if (snapshot.entries.isEmpty()) {
                        "Add a title locally or import an account from a tracking service."
                    } else {
                        "Try another search or status filter."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (snapshot.entries.isEmpty()) {
                    Button(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.padding(top = 12.dp),
                    ) {
                        Text("Add your first title")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().weight(1f),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(visible, key = { it.id }) { entry ->
                    Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(entry.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${entry.mediaType} · " +
                                        entry.status.lowercase().replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (entry.providers.isNotEmpty()) {
                                    Text(
                                        entry.providers.joinToString(" · ") { provider ->
                                            "${provider.providerName}: ${provider.progress.toInt()}/" +
                                                if (provider.totalUnits > 0) provider.totalUnits else "—"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                } else {
                                    Text(
                                        "Local only",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Text(
                                "${entry.progress.toInt()} / " +
                                    if (entry.totalUnits > 0) entry.totalUnits else "—",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                        if (entry.totalUnits > 0) {
                            androidx.compose.material3.LinearProgressIndicator(
                                progress = { (entry.progress / entry.totalUnits).toFloat().coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            )
                        }
                        if (entry.tags.isNotEmpty()) {
                            Text(
                                entry.tags.joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { editingEntryId = entry.id }) { Text("Edit") }
                            TextButton(
                                onClick = {
                                    onUpdateEntry(entry, (entry.progress - 1).coerceAtLeast(0.0), emptySet())
                                },
                                enabled = entry.progress > 0,
                            ) { Text("−1") }
                            TextButton(
                                onClick = {
                                    val next = (entry.progress + 1).let {
                                        if (entry.totalUnits > 0) it.coerceAtMost(entry.totalUnits.toDouble()) else it
                                    }
                                    onUpdateEntry(entry, next, emptySet())
                                },
                                enabled = entry.totalUnits <= 0 || entry.progress < entry.totalUnits,
                            ) { Text("+1") }
                            if (entry.providers.any { it.syncEnabled }) {
                                TextButton(
                                    onClick = {
                                        val targets = entry.providers.filter { it.syncEnabled }.map { it.trackerId }.toSet()
                                        onUpdateEntry(entry, entry.progress, targets)
                                    },
                                ) { Text("Sync") }
                            }
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var totalUnits by remember { mutableStateOf("") }
        var mediaType by remember { mutableStateOf("ANIME") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add to local library") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Title") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = totalUnits,
                        onValueChange = { totalUnits = it.filter(Char::isDigit) },
                        label = { Text("Total episodes / chapters (optional)") },
                        singleLine = true,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ANIME", "MANGA", "MOVIE", "TV").forEach { type ->
                            FilterChip(
                                selected = mediaType == type,
                                onClick = { mediaType = type },
                                label = { Text(type) },
                            )
                        }
                    }
                    Text(
                        "This saves locally. You can link a provider after adding it.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (title.isNotBlank()) onAddEntry(title.trim(), mediaType, totalUnits.toLongOrNull() ?: 0L)
                        showAddDialog = false
                    },
                    enabled = title.isNotBlank(),
                ) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } },
        )
    }

    val entryBeingEdited = snapshot.entries.firstOrNull { it.id == editingEntryId }
    if (entryBeingEdited != null && !showRemoveConfirmation) {
        var status by remember(entryBeingEdited.id) { mutableStateOf(entryBeingEdited.status) }
        var score by remember(entryBeingEdited.id) { mutableStateOf(entryBeingEdited.score.toString()) }
        var notes by remember(entryBeingEdited.id) { mutableStateOf(entryBeingEdited.notes) }
        var tags by remember(entryBeingEdited.id) { mutableStateOf(entryBeingEdited.tags.joinToString(", ")) }
        AlertDialog(
            onDismissRequest = { editingEntryId = null },
            title = { Text("Edit ${entryBeingEdited.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("CURRENT", "PLANNING", "COMPLETED", "PAUSED", "DROPPED", "REPEATING").forEach { option ->
                            FilterChip(
                                selected = status.equals(option, true),
                                onClick = { status = option },
                                label = { Text(option.lowercase().replaceFirstChar { it.uppercase() }) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = score,
                        onValueChange = { score = it },
                        label = { Text("Local score (0–10)") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Private notes") },
                        minLines = 2,
                    )
                    OutlinedTextField(
                        value = tags,
                        onValueChange = { tags = it },
                        label = { Text("Tags, separated by commas") },
                        singleLine = true,
                    )
                    if (entryBeingEdited.providers.isNotEmpty()) {
                        Text(
                            "This title is linked to tracking services. Remove those links from its tracking details before removing the local entry.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        "These edits are saved locally. Use “Sync to providers” on the title " +
                            "to send progress to linked services.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSaveEntry(
                            entryBeingEdited,
                            status,
                            score.toDoubleOrNull()?.coerceIn(0.0, 10.0) ?: entryBeingEdited.score,
                        )
                        onUpdateDetails(
                            entryBeingEdited.id,
                            notes,
                            tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct(),
                        )
                        editingEntryId = null
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = { showRemoveConfirmation = true },
                        enabled = entryBeingEdited.providers.isEmpty(),
                    ) { Text("Remove local") }
                    TextButton(onClick = { editingEntryId = null }) { Text("Cancel") }
                }
            },
        )
    }

    if (showRemoveConfirmation && entryBeingEdited != null) {
        AlertDialog(
            onDismissRequest = { showRemoveConfirmation = false },
            title = { Text("Remove from local Tracker?") },
            text = {
                Text(
                    "This removes the local entry and its pending updates. Your account entries on tracking websites are not deleted.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRemoveEntry(entryBeingEdited.id)
                        editingEntryId = null
                        showRemoveConfirmation = false
                    },
                ) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveConfirmation = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
internal fun TrackerServicesScreen(
    capabilities: List<TrackerProviderCapabilities>,
    snapshot: LocalTrackerSnapshot,
    onManageAccounts: () -> Unit,
    onProviderSyncChanged: (Long, Boolean) -> Unit,
    onOpenProvider: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text("Services", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                "See what each integration can actually import and sync.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(capabilities, key = { it.trackerId }) { service ->
                val pending = snapshot.pendingChanges.count { it.trackerId == service.trackerId }
                val linkedEntries = snapshot.entries.filter { entry ->
                    entry.providers.any { it.trackerId == service.trackerId }
                }
                val linkedProviderStates = linkedEntries.flatMap { entry ->
                    entry.providers.filter { it.trackerId == service.trackerId }
                }
                val syncEnabled = linkedProviderStates.any { it.syncEnabled }
                val lastSyncedAt = linkedProviderStates.maxOfOrNull { it.lastSyncedAt } ?: 0L
                Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(service.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (service.loggedIn) "Connected" else "Not connected",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (service.loggedIn) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        buildString {
                            append(if (service.supportsAnime) "Anime" else "")
                            if (service.supportsAnime && service.supportsManga) append(" · ")
                            append(if (service.supportsManga) "Manga" else "")
                            if (!service.supportsAnime && !service.supportsManga) append("No media types reported")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        when {
                            service.importsFullAccountLibrary -> "Full account-library import"
                            service.importsExistingAnimetailLinks -> "Existing Animetail links only"
                            else -> "Account import unavailable"
                        } + if (service.supportsQueuedUpdates) " · Offline queue" else " · No offline queue",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(
                        "${linkedEntries.size} linked titles · $pending pending updates",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (linkedProviderStates.isNotEmpty()) {
                        Row(
                            Modifier.fillMaxWidth().padding(top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Sync updates", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    if (syncEnabled) "Offline edits can be sent to this service"
                                    else "Provider updates are paused",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = syncEnabled,
                                onCheckedChange = { onProviderSyncChanged(service.trackerId, it) },
                            )
                        }
                        if (lastSyncedAt > 0L) {
                            Text(
                                "Last synced: " + java.text.DateFormat.getDateTimeInstance()
                                    .format(java.util.Date(lastSyncedAt)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    service.limitation?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { onOpenProvider(service.trackerId) }) {
                        Text("Open ${service.name} workspace")
                    }
                }
                HorizontalDivider()
            }
            item {
                OutlinedButton(
                    onClick = onManageAccounts,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                ) {
                    Text("Connect or manage accounts")
                }
            }
        }
    }
}

@Composable
internal fun TrackerSyncScreen(
    snapshot: LocalTrackerSnapshot,
    onSync: () -> Unit,
    onRetryFailure: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedPage by rememberSaveable { mutableStateOf("QUEUE") }
    var selectedProvider by rememberSaveable { mutableStateOf("ALL") }
    var selectedOutcome by rememberSaveable { mutableStateOf("ALL") }

    val providers = (snapshot.pendingChanges.map { it.trackerId } + snapshot.syncHistory.map { it.trackerId })
        .distinct()
        .map { id ->
            id.toString() to (
                TrackerSource.entries.firstOrNull { it.id == id }?.displayName ?: "Service $id"
                )
        }
        .sortedBy { it.second }
    val failedCount = snapshot.pendingChanges.count { it.lastError != null }
    val permanentCount = snapshot.pendingChanges.count { it.permanentFailure }
    val visibleChanges = snapshot.pendingChanges.filter {
        selectedProvider == "ALL" || it.trackerId.toString() == selectedProvider
    }
    val visibleHistory = snapshot.syncHistory.filter { item ->
        (selectedProvider == "ALL" || item.trackerId.toString() == selectedProvider) &&
            (selectedOutcome == "ALL" || item.outcome == selectedOutcome)
    }
    val lastSuccessfulByProvider = snapshot.entries
        .flatMap { it.providers }
        .filter { it.lastSyncedAt > 0L }
        .groupBy { it.trackerId }
        .mapValues { (_, states) -> states.maxOf { it.lastSyncedAt } }
        .toList()
        .sortedByDescending { it.second }

    Column(modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text("Sync centre", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                "${snapshot.pendingChanges.size} waiting · $failedCount failed · $permanentCount need manual recovery",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onSync,
                enabled = snapshot.pendingChanges.any { !it.permanentFailure },
                modifier = Modifier.padding(top = 10.dp),
            ) {
                Text("Sync ready updates")
            }
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FilterChip(
                selected = selectedPage == "QUEUE",
                onClick = { selectedPage = "QUEUE" },
                label = { Text("Queue · ${snapshot.pendingChanges.size}") },
            )
            FilterChip(
                selected = selectedPage == "HISTORY",
                onClick = { selectedPage = "HISTORY" },
                label = { Text("History · ${snapshot.syncHistory.size}") },
            )
        }
        if (providers.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = selectedProvider == "ALL",
                    onClick = { selectedProvider = "ALL" },
                    label = { Text("All services") },
                )
                providers.forEach { (id, name) ->
                    FilterChip(
                        selected = selectedProvider == id,
                        onClick = { selectedProvider = id },
                        label = { Text(name) },
                    )
                }
            }
        }

        if (selectedPage == "QUEUE") {
            if (visibleChanges.isEmpty()) {
                Column(
                    Modifier.fillMaxSize().weight(1f).padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        if (snapshot.pendingChanges.isEmpty()) "Queue is clear" else "No updates for this service",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        if (snapshot.pendingChanges.isEmpty()) {
                            "New offline edits will appear here when they need to reach a provider."
                        } else {
                            "Choose another service to view its queued updates."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (snapshot.pendingChanges.isNotEmpty()) {
                        TextButton(onClick = { selectedProvider = "ALL" }) { Text("Show all services") }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().weight(1f),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(visibleChanges, key = { it.id }) { change ->
                        val title = snapshot.entries.firstOrNull { it.id == change.entryId }?.title ?: "Unknown title"
                        val providerName = TrackerSource.entries.firstOrNull { it.id == change.trackerId }?.displayName
                            ?: "Service ${change.trackerId}"
                        val error = change.lastError.orEmpty()
                        val failureCategory = when {
                            change.permanentFailure && (error.contains("disconnect", true) || error.contains("login", true) || error.contains("auth", true)) -> "Account / authentication"
                            change.permanentFailure -> "Provider or data issue"
                            error.contains("429") || error.contains("rate limit", true) -> "Rate limited"
                            error.contains("timeout", true) || error.contains("network", true) || error.contains("connect", true) -> "Connection issue"
                            error.isNotBlank() -> "Temporary provider error"
                            else -> null
                        }
                        Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 12.dp)) {
                            Text(title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "$providerName · ${change.status} · progress ${change.progress}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                when {
                                    change.permanentFailure -> "Manual recovery required"
                                    change.lastError != null && change.nextAttemptAt > System.currentTimeMillis() -> "Retry scheduled · attempt ${change.attempts}"
                                    change.lastError != null -> "Retry available · attempt ${change.attempts}"
                                    else -> "Waiting to sync"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (change.permanentFailure) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (failureCategory != null) {
                                Text(failureCategory, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                            }
                            change.lastError?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                            if (change.lastError != null) {
                                TextButton(onClick = { onRetryFailure(change.id) }) {
                                    Text(if (change.permanentFailure) "Retry this update" else "Retry now")
                                }
                            }
                        }
                        HorizontalDivider()
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().weight(1f),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (lastSuccessfulByProvider.isNotEmpty()) {
                    item(key = "last_sync_heading") {
                        Text(
                            "Last successful sync by service",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                        )
                    }
                    items(lastSuccessfulByProvider, key = { "last_sync_${it.first}" }) { (trackerId, timestamp) ->
                        val providerName = TrackerSource.entries.firstOrNull { it.id == trackerId }?.displayName
                            ?: "Service $trackerId"
                        Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp)) {
                            Text(providerName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                java.text.DateFormat.getDateTimeInstance().format(java.util.Date(timestamp)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        HorizontalDivider()
                    }
                }
                item(key = "history_heading") {
                    Text(
                        "Recent activity",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                    )
                }
                item(key = "history_outcome_filter") {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("ALL", "SUCCESS", "FAILED").forEach { outcome ->
                            FilterChip(
                                selected = selectedOutcome == outcome,
                                onClick = { selectedOutcome = outcome },
                                label = { Text(when (outcome) {
                                    "SUCCESS" -> "Successful"
                                    "FAILED" -> "Failed"
                                    else -> "All activity"
                                }) },
                            )
                        }
                    }
                }
                if (visibleHistory.isEmpty()) {
                    item(key = "history_empty") {
                        Column(Modifier.fillMaxWidth().padding(vertical = 24.dp)) {
                            Text("No sync activity yet", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Successful and failed provider updates will be recorded here. The history is stored locally.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    items(visibleHistory, key = { it.id }) { item ->
                        Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 10.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                Text(
                                    if (item.outcome == "SUCCESS") "Synced" else "Failed",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (item.outcome == "SUCCESS") MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.error,
                                )
                            }
                            Text(
                                "${item.providerName} · ${item.mediaType} · ${item.status} · progress ${item.progress}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                java.text.DateFormat.getDateTimeInstance().format(java.util.Date(item.occurredAt)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            item.error?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                            if (item.permanentFailure) {
                                Text(
                                    "Automatic retries stopped for this attempt.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                        HorizontalDivider()
                    }
                }
                item(key = "history_retention") {
                    Text(
                        "Showing up to 200 recent sync events stored on this device.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                }
            }
        }
    }
}


/** Provider-scoped workspace; only exposes fields and actions supported by the current adapter. */
@Composable
internal fun TrackerProviderWorkspaceScreen(
    capability: TrackerProviderCapabilities,
    snapshot: LocalTrackerSnapshot,
    onManageAccounts: () -> Unit,
    onSync: () -> Unit,
    onProviderSyncChanged: (Long, Boolean) -> Unit,
    onOpenTrackingUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedMedia by rememberSaveable(capability.trackerId) { mutableStateOf("ALL") }
    var selectedStatus by rememberSaveable(capability.trackerId) { mutableStateOf("ALL") }
    var query by rememberSaveable(capability.trackerId) { mutableStateOf("") }
    val linked = snapshot.entries.mapNotNull { entry ->
        entry.providers.firstOrNull { it.trackerId == capability.trackerId }?.let { entry to it }
    }
    val enabled = linked.any { it.second.syncEnabled }
    val pending = snapshot.pendingChanges.count { it.trackerId == capability.trackerId }
    val successful = snapshot.syncHistory.count { it.trackerId == capability.trackerId && it.outcome == "SUCCESS" }
    val failed = snapshot.syncHistory.count { it.trackerId == capability.trackerId && it.outcome == "FAILED" }
    val visible = linked.filter { (entry, provider) ->
        (selectedMedia == "ALL" || entry.mediaType.equals(selectedMedia, true)) &&
            (selectedStatus == "ALL" || entry.status.equals(selectedStatus, true) || provider.status.equals(selectedStatus, true)) &&
            (query.isBlank() || entry.title.contains(query, true) || entry.alternateTitles.any { it.contains(query, true) })
    }.sortedBy { it.first.title.lowercase() }

    Column(modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Text(capability.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    if (capability.loggedIn) "Account connected" else "Account not connected",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (capability.loggedIn) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text("Dedicated workspace · provider-linked data stays separate from other services.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TrackerMetric("Titles", linked.size.toString(), Modifier.weight(1f))
                    TrackerMetric("Queued", pending.toString(), Modifier.weight(1f))
                    TrackerMetric("Synced", successful.toString(), Modifier.weight(1f))
                    TrackerMetric("Failed", failed.toString(), Modifier.weight(1f))
                }
            }
            item { HorizontalDivider() }
            item {
                Text("Provider controls", style = MaterialTheme.typography.titleMedium)
                Text(
                    when {
                        capability.importsFullAccountLibrary -> "This integration supports full account-library import."
                        capability.importsExistingAnimetailLinks -> "This integration currently exposes linked Animetail entries; full account import is not available."
                        else -> "This integration has no account-library importer in the current adapter."
                    },
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (linked.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text("Sync this service", style = MaterialTheme.typography.bodyMedium)
                            Text(if (enabled) "Provider updates are enabled" else "Provider updates are paused",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = enabled, onCheckedChange = { onProviderSyncChanged(capability.trackerId, it) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onManageAccounts) { Text("Account & login") }
                    Button(onClick = onSync, enabled = pending > 0) { Text("Sync queued") }
                }
            }
            item { HorizontalDivider() }
            item {
                Text("Your ${capability.name} library", style = MaterialTheme.typography.titleMedium)
                Text("Provider-native status, progress and score are shown where Animetail has them. The offline library remains available when this account is disconnected.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (capability.supportsAnime && capability.supportsManga) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("ALL", "ANIME", "MANGA").forEach { type ->
                            FilterChip(selected = selectedMedia == type, onClick = { selectedMedia = type },
                                label = { Text(if (type == "ALL") "All" else type.lowercase().replaceFirstChar { it.uppercase() }) })
                        }
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ALL", "CURRENT", "PLANNING", "COMPLETED", "PAUSED", "DROPPED", "REPEATING").forEach { status ->
                        FilterChip(selected = selectedStatus == status, onClick = { selectedStatus = status },
                            label = { Text(status.lowercase().replaceFirstChar { it.uppercase() }) })
                    }
                }
            }
            item {
                OutlinedTextField(value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
                    singleLine = true, label = { Text("Search this provider's library") })
            }
            if (visible.isEmpty()) {
                item {
                    Column(Modifier.fillMaxWidth().padding(vertical = 28.dp)) {
                        Text("No matching titles", style = MaterialTheme.typography.titleMedium)
                        Text(if (linked.isEmpty()) "Connect this service and import its supported library, or add provider links from a title in Animetail."
                            else "Try another status, media type or search term.",
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                items(visible, key = { it.first.id }) { (entry, provider) ->
                    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                        Text(entry.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text("${entry.mediaType} · ${provider.status.ifBlank { entry.status }} · ${provider.progress.toInt()}/${provider.totalUnits.takeIf { it > 0L } ?: entry.totalUnits}",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (provider.score > 0.0) Text("Provider score: ${provider.score}/10", style = MaterialTheme.typography.labelSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (provider.trackingUrl.isNotBlank()) {
                                TextButton(onClick = { onOpenTrackingUrl(provider.trackingUrl) }) { Text("Open on ${capability.name}") }
                            }
                            if (provider.isPrivate) Text("Private", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                        }
                    }
                    HorizontalDivider()
                }
            }
            item {
                capability.limitation?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
    }
}
