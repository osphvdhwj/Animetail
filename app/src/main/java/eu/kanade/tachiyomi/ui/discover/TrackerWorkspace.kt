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
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
    onOpenLibrary: () -> Unit,
    onOpenServices: () -> Unit,
    onOpenSync: () -> Unit,
    onImport: () -> Unit,
    onSync: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val entries = snapshot.entries
    val current = entries.count { entry ->
        entry.status.equals("CURRENT", true) ||
            entry.status.equals("WATCHING", true) ||
            entry.status.equals("READING", true)
    }
    val planned = entries.count { it.status.equals("PLANNING", true) }
    val completed = entries.count { it.status.equals("COMPLETED", true) }
    val connected = capabilities.count { it.loggedIn }
    val pending = snapshot.pendingChanges.size

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(
                    "Your tracking, in one place",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "Your local library stays available offline. Provider updates are queued separately.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TrackerMetricCard("Library", entries.size.toString(), Modifier.weight(1f))
                TrackerMetricCard("In progress", current.toString(), Modifier.weight(1f))
            }
        }
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TrackerMetricCard("Planned", planned.toString(), Modifier.weight(1f))
                TrackerMetricCard("Completed", completed.toString(), Modifier.weight(1f))
            }
        }
        item {
            Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Sync status", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("$connected of ${capabilities.size} services connected · $pending changes waiting")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onOpenSync) { Text("View queue") }
                        Button(onClick = onSync, enabled = pending > 0) { Text("Sync now") }
                    }
                }
            }
        }
        item {
            Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Get started", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Import connected accounts or add titles directly to your local library.")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onImport) { Text("Import accounts") }
                        Button(onClick = onOpenLibrary) { Text("Open library") }
                    }
                }
            }
        }
        item {
            OutlinedButton(
                onClick = onOpenServices,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            ) { Text("Manage tracking services") }
        }
        item { Spacer(Modifier.height(20.dp)) }
    }
}

@Composable
private fun TrackerMetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(Modifier.padding(16.dp)) {
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun TrackerLibraryScreen(
    snapshot: LocalTrackerSnapshot,
    onAddEntry: (String, String, Long) -> Unit,
    onUpdateEntry: (LocalTrackerEntry, Double, Set<Long>) -> Unit,
    onSaveEntry: (LocalTrackerEntry, String, Double) -> Unit,
    onUpdateDetails: (String, String, List<String>) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var selectedStatus by rememberSaveable { mutableStateOf("ALL") }
    var selectedType by rememberSaveable { mutableStateOf("ALL") }
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var editingEntryId by rememberSaveable { mutableStateOf<String?>(null) }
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
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        entry.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        "${entry.mediaType} · " +
                                            entry.status.lowercase().replaceFirstChar { it.uppercase() },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    "${entry.progress.toInt()} / " +
                                        if (entry.totalUnits > 0) entry.totalUnits else "—",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                            if (entry.tags.isNotEmpty()) {
                                Text(
                                    entry.tags.joinToString(" · "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { editingEntryId = entry.id }) { Text("Edit") }
                                OutlinedButton(
                                    onClick = {
                                        onUpdateEntry(entry, (entry.progress - 1).coerceAtLeast(0.0), emptySet())
                                    },
                                    enabled = entry.progress > 0,
                                ) { Text("−1") }
                                Button(
                                    onClick = {
                                        val next = (entry.progress + 1).let {
                                            if (entry.totalUnits > 0) {
                                                it.coerceAtMost(entry.totalUnits.toDouble())
                                            } else {
                                                it
                                            }
                                        }
                                        onUpdateEntry(entry, next, emptySet())
                                    },
                                    enabled = entry.totalUnits <= 0 || entry.progress < entry.totalUnits,
                                ) { Text("Local +1") }
                                if (entry.providers.any { it.syncEnabled }) {
                                    OutlinedButton(
                                        onClick = {
                                            val targets = entry.providers
                                                .filter { it.syncEnabled }
                                                .map { it.trackerId }
                                                .toSet()
                                            val next = (entry.progress + 1).let {
                                                if (entry.totalUnits > 0) {
                                                    it.coerceAtMost(entry.totalUnits.toDouble())
                                                } else {
                                                    it
                                                }
                                            }
                                            onUpdateEntry(entry, next, targets)
                                        },
                                    ) { Text("Queue provider update") }
                                }
                            }
                        }
                    }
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
    if (entryBeingEdited != null) {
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
                    Text(
                        "These edits are saved locally. Use “Queue provider update” on the title " +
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
            dismissButton = { TextButton(onClick = { editingEntryId = null }) { Text("Cancel") } },
        )
    }
}

@Composable
internal fun TrackerServicesScreen(
    capabilities: List<TrackerProviderCapabilities>,
    snapshot: LocalTrackerSnapshot,
    onManageAccounts: () -> Unit,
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
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                service.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                if (service.loggedIn) "Connected" else "Not connected",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (service.loggedIn) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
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
                                service.importsFullAccountLibrary -> "Full account-library import supported"
                                service.importsExistingAnimetailLinks -> "Imports entries already linked in Animetail"
                                else -> "No library import capability reported"
                            },
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(
                            if (service.supportsQueuedUpdates) {
                                "Queued updates supported"
                            } else {
                                "Queued updates not available"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (pending > 0) {
                            Text(
                                "$pending pending changes",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.tertiary,
                            )
                        }
                        service.limitation?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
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
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text("Sync centre", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                "${snapshot.pendingChanges.size} changes waiting to reach their services",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onSync,
                enabled = snapshot.pendingChanges.isNotEmpty(),
                modifier = Modifier.padding(top = 10.dp),
            ) {
                Text("Retry pending updates")
            }
        }
        if (snapshot.pendingChanges.isEmpty()) {
            Column(Modifier.fillMaxSize().weight(1f).padding(24.dp), verticalArrangement = Arrangement.Center) {
                Text("Queue is clear", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Local changes will appear here when a provider update needs to be sent.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().weight(1f),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(snapshot.pendingChanges, key = { it.id }) { change ->
                    val title = snapshot.entries.firstOrNull { it.id == change.entryId }?.title ?: "Unknown title"
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            val providerName = TrackerSource.entries
                                .firstOrNull { it.id == change.trackerId }
                                ?.displayName ?: "Service ${change.trackerId}"
                            Text(
                                "$providerName · ${change.status} · progress ${change.progress}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Text(
                                "Attempts: ${change.attempts}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            change.lastError?.let {
                                Text(
                                    it,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
