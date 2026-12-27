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
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.data.discover.tracking.LocalTrackerEntry
import eu.kanade.tachiyomi.data.discover.tracking.LocalTrackerSnapshot
import eu.kanade.tachiyomi.data.discover.tracking.TrackerProviderCapabilities
import eu.kanade.tachiyomi.data.discover.tracking.TrackerCatalogItem
import eu.kanade.presentation.components.relativeDateText
import eu.kanade.presentation.design.DS
import eu.kanade.tachiyomi.data.discover.tracking.TrackerSyncReport

internal enum class TrackerWorkspacePage(val label: String) {
    HOME("Home"),
    LIBRARY("Library"),
    DISCOVER("Discover"),
    PROFILE("Profile"),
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
            .padding(
                horizontal = DS.Spacing.screenHorizontal,
                vertical = DS.Spacing.xs,
            ),
        horizontalArrangement = Arrangement.spacedBy(DS.Spacing.tight),
    ) {
        TrackerWorkspacePage.entries.forEach { page ->
            val isSelected = selected == page
            Surface(
                onClick = { onSelect(page) },
                shape = DS.radiusPill,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                contentColor = if (isSelected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                tonalElevation = DS.elevationNone,
                modifier = Modifier.semantics {
                    role = Role.Tab
                    this.selected = isSelected
                },
            ) {
                Text(
                    text = page.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    modifier = Modifier.padding(
                        horizontal = DS.Spacing.segmentedHorizontal,
                        vertical = DS.Spacing.segmentedVertical,
                    ),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun TrackerFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = DS.radiusPill,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        contentColor = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        modifier = Modifier.semantics {
            role = Role.RadioButton
            this.selected = selected
        },
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = DS.Spacing.pillHorizontal,
                vertical = DS.Spacing.pillVertical,
            ),
        ) {
            label()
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
    val planned = entries.count {
        it.status.equals("PLANNING", true) ||
            it.status.equals("PLAN_TO_WATCH", true) ||
            it.status.equals("PLAN_TO_READ", true)
    }
    val completed = entries.count { it.status.equals("COMPLETED", true) }
    val connected = capabilities.count { it.loggedIn }
    val pending = snapshot.pendingChanges.size
    val conflicts = snapshot.syncConflicts.size

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            horizontal = DS.Spacing.screenHorizontal,
            vertical = DS.Spacing.md,
        ),
        verticalArrangement = Arrangement.spacedBy(DS.Spacing.md),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(DS.Spacing.xs)) {
                Text(
                    "Your tracking, at a glance",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "One local library for anime, manga and the services you use. Your progress stays available offline.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(DS.Spacing.sm)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DS.Spacing.xs),
                ) {
                    TrackerMetric("Titles", entries.size.toString(), Modifier.weight(1f))
                    TrackerMetric("In progress", current.toString(), Modifier.weight(1f))
                    TrackerMetric("Planned", planned.toString(), Modifier.weight(1f))
                    TrackerMetric("Completed", completed.toString(), Modifier.weight(1f))
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(DS.Spacing.sm)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(DS.Spacing.xxs)) {
                        Text("Your library", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            if (entries.isEmpty()) "Start with a title or import a connected account."
                            else "${entries.size} saved titles across your tracking services",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = onOpenLibrary) { Text("Open library") }
                }
                if (entries.isEmpty()) {
                    Text(
                        "Nothing here yet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(DS.Spacing.sm)) {
                        Button(onClick = onOpenServices) { Text("Connect a service") }
                        TextButton(onClick = onImport, enabled = !isImporting) {
                            Text(if (isImporting) "Importing…" else "Import lists")
                        }
                    }
                }
            }
        }
        item {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(verticalArrangement = Arrangement.spacedBy(DS.Spacing.sm)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(DS.Spacing.xxs)) {
                        Text("Services", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "$connected connected · ${capabilities.size} available",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = onOpenServices) { Text("Manage") }
                }
                if (capabilities.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(DS.Spacing.xs),
                    ) {
                        capabilities.filter { it.loggedIn }.forEach { service ->
                            Surface(
                                shape = DS.radiusPill,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ) {
                                Text(
                                    service.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(
                                        horizontal = DS.Spacing.pillHorizontal,
                                        vertical = DS.Spacing.pillVertical,
                                    ),
                                )
                            }
                        }
                        if (connected == 0) {
                            Text(
                                "No services connected",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        item {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Column(verticalArrangement = Arrangement.spacedBy(DS.Spacing.sm)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(DS.Spacing.xxs)) {
                        Text("Sync center", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            when {
                                conflicts > 0 -> "$pending pending · $conflicts conflicts need review"
                                pending > 0 -> "$pending changes waiting to sync"
                                else -> "Everything is up to date"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (conflicts > 0) MaterialTheme.colorScheme.error
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = onOpenSync) { Text("View queue") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(DS.Spacing.sm)) {
                    FilledTonalButton(onClick = onSync, enabled = pending > 0) {
                        Text("Sync now")
                    }
                    if (pending > 0 || conflicts > 0) {
                        TextButton(onClick = onOpenSync) { Text("Review changes") }
                    }
                }
                if (syncReport.failed > 0) {
                    Text(
                        "${syncReport.failed} update(s) failed. Changes remain saved locally and can be retried.",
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
        if (syncReport.importedEntries > 0) {
            item {
                Text(
                    "Last import: ${syncReport.importedEntries} entries added or updated.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        item {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(DS.Spacing.xxs)) {
                    Text("Bring your lists together", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Import account libraries into your offline-first Tracker.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = onImport, enabled = !isImporting) {
                    Text(if (isImporting) "Importing…" else "Import")
                }
            }
        }
    }
}

@Composable
private fun TrackerMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.padding(end = DS.Spacing.sm), verticalArrangement = Arrangement.spacedBy(DS.Spacing.xxs)) {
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
    onSaveEntry: (LocalTrackerEntry, String, Double, String, List<String>) -> Unit,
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
            Modifier.fillMaxWidth().padding(horizontal = DS.Spacing.screenHorizontal, vertical = DS.Spacing.sm),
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
            modifier = Modifier.fillMaxWidth().padding(horizontal = DS.Spacing.screenHorizontal),
            label = { Text("Search your library") },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    TextButton(onClick = { query = "" }) { Text("Clear") }
                }
            },
            singleLine = true,
        )
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = DS.Spacing.md, vertical = DS.Spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(DS.Spacing.compact),
        ) {
            statuses.forEach { status ->
                TrackerFilterChip(
                    selected = selectedStatus == status,
                    onClick = { selectedStatus = status },
                    label = { Text(status.lowercase().replaceFirstChar { it.uppercase() }) },
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = DS.Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(DS.Spacing.compact),
        ) {
            listOf("ALL", "ANIME", "MANGA", "MOVIE", "TV").forEach { type ->
                TrackerFilterChip(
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
                    entry.alternateTitles.any { it.contains(query, ignoreCase = true) } ||
                    entry.tags.any { it.contains(query, true) } ||
                    entry.notes.contains(query, ignoreCase = true) ||
                    entry.providers.any { it.providerName.contains(query, ignoreCase = true) }
                ) &&
                (
                    selectedStatus == "ALL" ||
                        when (selectedStatus) {
                            "CURRENT" -> entry.status.equals("CURRENT", true) ||
                                entry.status.equals("WATCHING", true) ||
                                entry.status.equals("READING", true)
                            "PLANNING" -> entry.status.equals("PLANNING", true) ||
                                entry.status.equals("PLAN_TO_WATCH", true) ||
                                entry.status.equals("PLAN_TO_READ", true)
                            "PAUSED" -> entry.status.equals("PAUSED", true) ||
                                entry.status.equals("ON_HOLD", true)
                            "REPEATING" -> entry.status.equals("REPEATING", true) ||
                                entry.status.equals("REWATCHING", true) ||
                                entry.status.equals("REREADING", true)
                            else -> entry.status.equals(selectedStatus, true)
                        }
                    ) &&
                (
                    selectedType == "ALL" || entry.mediaType.equals(selectedType, true)
                )
        }
        if (visible.isEmpty()) {
            Column(Modifier.fillMaxSize().weight(1f).padding(DS.Spacing.xxl), verticalArrangement = Arrangement.Center) {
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
                if (snapshot.entries.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            query = ""
                            selectedStatus = "ALL"
                            selectedType = "ALL"
                        },
                    ) {
                        Text("Clear search and filters")
                    }
                }
                if (snapshot.entries.isEmpty()) {
                    Button(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.padding(top = DS.Spacing.md),
                    ) {
                        Text("Add your first title")
                    }
                }
            }
        } else {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = DS.Spacing.screenHorizontal, vertical = DS.Spacing.xs),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    if (visible.size == snapshot.entries.size) "All titles" else "Filtered results",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "${visible.size} of ${snapshot.entries.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize().weight(1f),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = DS.Spacing.md, vertical = DS.Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(DS.Spacing.sm),
            ) {
                items(visible, key = { it.id }) { entry ->
                    Column(Modifier.fillMaxWidth().padding(horizontal = DS.Spacing.xs, vertical = DS.Spacing.listItemVertical)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(DS.Spacing.xxs)) {
                                Text(entry.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    entry.mediaType,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (entry.providers.isNotEmpty()) {
                                    Text(
                                        entry.providers.joinToString(" · ") { provider ->
                                            "${provider.providerName}: ${provider.progress.toString().removeSuffix(".0")}/" +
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
                            Surface(
                                shape = DS.radiusPill,
                                color = if (entry.status.equals("COMPLETED", true)) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                contentColor = if (entry.status.equals("COMPLETED", true)) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            ) {
                                Text(
                                    entry.status.lowercase().replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(
                                        horizontal = DS.Spacing.pillHorizontal,
                                        vertical = DS.Spacing.pillVertical,
                                    ),
                                )
                            }
                        }
                        if (entry.totalUnits > 0) {
                            val progressFraction = (entry.progress / entry.totalUnits).toFloat().coerceIn(0f, 1f)
                            Row(
                                Modifier.fillMaxWidth().padding(top = DS.Spacing.sm),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    "Progress",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    "${entry.progress.toString().removeSuffix(".0")} / ${entry.totalUnits} · ${(progressFraction * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            androidx.compose.material3.LinearProgressIndicator(
                                progress = { progressFraction },
                                modifier = Modifier.fillMaxWidth().padding(top = DS.Spacing.xs),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            )
                        } else {
                            Text(
                                "Progress: ${entry.progress.toString().removeSuffix(".0")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = DS.Spacing.sm),
                            )
                        }
                        if (entry.tags.isNotEmpty()) {
                            Text(
                                entry.tags.joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = DS.Spacing.xs),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(DS.Spacing.inline)) {
                            TextButton(onClick = { editingEntryId = entry.id }) { Text("Edit") }
                            TextButton(
                                onClick = {
                                    onUpdateEntry(entry, (entry.progress - 1).coerceAtLeast(0.0), emptySet())
                                },
                                modifier = Modifier.semantics {
                                    contentDescription = "Decrease progress for ${entry.title} by one"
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
                                modifier = Modifier.semantics {
                                    contentDescription = "Increase progress for ${entry.title} by one"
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
        val totalUnitsValue = totalUnits.toLongOrNull()
        val totalUnitsIsValid = totalUnits.isBlank() || (totalUnitsValue != null && totalUnitsValue >= 0L)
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
                        supportingText = {
                            if (!totalUnitsIsValid) Text("Enter a smaller whole number.")
                        },
                        isError = !totalUnitsIsValid,
                        singleLine = true,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(DS.Spacing.compact)) {
                        listOf("ANIME", "MANGA", "MOVIE", "TV").forEach { type ->
                            TrackerFilterChip(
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
                        if (title.isNotBlank() && totalUnitsIsValid) {
                            onAddEntry(title.trim(), mediaType, totalUnitsValue ?: 0L)
                            showAddDialog = false
                        }
                    },
                    enabled = title.isNotBlank() && totalUnitsIsValid,
                ) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } },
        )
    }

    val entryBeingEdited = snapshot.entries.firstOrNull { it.id == editingEntryId }
    if (entryBeingEdited != null && !showRemoveConfirmation) {
        var status by remember(entryBeingEdited.id) { mutableStateOf(entryBeingEdited.status) }
        var score by remember(entryBeingEdited.id) { mutableStateOf(entryBeingEdited.score.toString()) }
        val parsedScore = score.toDoubleOrNull()
        val scoreIsValid = score.isBlank() || (parsedScore != null && parsedScore in 0.0..10.0)
        var notes by remember(entryBeingEdited.id) { mutableStateOf(entryBeingEdited.notes) }
        var tags by remember(entryBeingEdited.id) { mutableStateOf(entryBeingEdited.tags.joinToString(", ")) }
        AlertDialog(
            onDismissRequest = { editingEntryId = null },
            title = { Text("Edit ${entryBeingEdited.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(DS.Spacing.sm)) {
                    Row(
                        Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(DS.Spacing.compact),
                    ) {
                        listOf("CURRENT", "PLANNING", "COMPLETED", "PAUSED", "DROPPED", "REPEATING").forEach { option ->
                            TrackerFilterChip(
                                selected = status.equals(option, true),
                                onClick = { status = option },
                                label = { Text(option.lowercase().replaceFirstChar { it.uppercase() }) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = score,
                        onValueChange = { value ->
                            if (value.all { it.isDigit() || it == '.' } && value.count { it == '.' } <= 1) {
                                score = value
                            }
                        },
                        label = { Text("Local score (0–10)") },
                        supportingText = {
                            if (!scoreIsValid) Text("Enter a score from 0 to 10.")
                        },
                        isError = !scoreIsValid,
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
                    enabled = scoreIsValid,
                    onClick = {
                        onSaveEntry(
                            entryBeingEdited,
                            status,
                            parsedScore?.takeIf { scoreIsValid } ?: entryBeingEdited.score,
                            notes,
                            tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct(),
                        )
                        editingEntryId = null
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(DS.Spacing.inline)) {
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
        val connectedCount = capabilities.count { it.loggedIn }
        val linkedTitleCount = snapshot.entries.count { entry ->
            entry.providers.any { provider -> capabilities.any { it.trackerId == provider.trackerId && it.loggedIn } }
        }
        Column(
            Modifier.padding(horizontal = DS.Spacing.screenHorizontal, vertical = DS.Spacing.md),
            verticalArrangement = Arrangement.spacedBy(DS.Spacing.xs),
        ) {
            Text("Services", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                "See what each integration can actually import and sync.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                Modifier.fillMaxWidth().padding(top = DS.Spacing.sm),
                horizontalArrangement = Arrangement.spacedBy(DS.Spacing.xl),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(DS.Spacing.xxs)) {
                    Text("$connectedCount / ${capabilities.size}", style = MaterialTheme.typography.titleLarge)
                    Text("Connected", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(verticalArrangement = Arrangement.spacedBy(DS.Spacing.xxs)) {
                    Text(linkedTitleCount.toString(), style = MaterialTheme.typography.titleLarge)
                    Text("Titles linked", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Column(verticalArrangement = Arrangement.spacedBy(DS.Spacing.xxs)) {
                    Text(snapshot.pendingChanges.size.toString(), style = MaterialTheme.typography.titleLarge)
                    Text("Pending", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        HorizontalDivider()
        LazyColumn(
            modifier = Modifier.fillMaxSize().weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = DS.Spacing.md, vertical = DS.Spacing.inline),
            verticalArrangement = Arrangement.spacedBy(DS.Spacing.sm),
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
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = DS.Spacing.xs, vertical = DS.Spacing.listItemVertical),
                    verticalArrangement = Arrangement.spacedBy(DS.Spacing.xs),
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    ) {
                        Text(service.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Surface(
                            shape = DS.radiusPill,
                            color = if (service.loggedIn) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = if (service.loggedIn) MaterialTheme.colorScheme.onSecondaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        ) {
                            Text(
                                if (service.loggedIn) "Connected" else "Not connected",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = DS.Spacing.pillHorizontal, vertical = DS.Spacing.pillVertical),
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(DS.Spacing.xs)) {
                        if (service.supportsAnime) {
                            Surface(shape = DS.radiusPill, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                                Text("Anime", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = DS.Spacing.pillHorizontal, vertical = DS.Spacing.pillVertical))
                            }
                        }
                        if (service.supportsManga) {
                            Surface(shape = DS.radiusPill, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                                Text("Manga", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = DS.Spacing.pillHorizontal, vertical = DS.Spacing.pillVertical))
                            }
                        }
                        if (!service.supportsAnime && !service.supportsManga) {
                            Text("No media types reported", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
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
                            Modifier.fillMaxWidth().padding(top = DS.Spacing.compact),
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
                                modifier = Modifier.semantics {
                                    contentDescription = "Sync updates for ${service.name}"
                                },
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
                    modifier = Modifier.fillMaxWidth().padding(vertical = DS.Spacing.sm),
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
    onRetryPermanentFailure: (String) -> Unit,
    onKeepLocalConflict: (String) -> Unit,
    onAcceptRemoteConflict: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedPage by rememberSaveable { mutableStateOf("QUEUE") }
    var selectedProvider by rememberSaveable { mutableStateOf("ALL") }
    var selectedOutcome by rememberSaveable { mutableStateOf("ALL") }
    var showAllConflicts by rememberSaveable { mutableStateOf(false) }

    val providers = (
        snapshot.pendingChanges.map { it.trackerId } +
            snapshot.syncHistory.map { it.trackerId } +
            snapshot.syncConflicts.map { it.trackerId } +
            snapshot.entries.flatMap { entry -> entry.providers.map { it.trackerId } }
        )
        .distinct()
        .map { id ->
            id.toString() to (
                TrackerSource.entries.firstOrNull { it.id == id }?.displayName ?: "Service $id"
                )
        }
        .sortedBy { it.second }
    val readyCount = snapshot.pendingChanges.count { !it.permanentFailure }
    val visibleChanges = snapshot.pendingChanges.filter {
        selectedProvider == "ALL" || it.trackerId.toString() == selectedProvider
    }
    val visibleConflicts = snapshot.syncConflicts.filter {
        selectedProvider == "ALL" || it.trackerId.toString() == selectedProvider
    }
    val failedCount = visibleChanges.count { it.lastError != null }
    val permanentCount = visibleChanges.count { it.permanentFailure }
    val visibleHistory = snapshot.syncHistory.filter { item ->
        (selectedProvider == "ALL" || item.trackerId.toString() == selectedProvider) &&
            (selectedOutcome == "ALL" || item.outcome == selectedOutcome)
    }
    val lastSuccessfulByProvider = snapshot.entries
        .flatMap { it.providers }
        .filter { selectedProvider == "ALL" || it.trackerId.toString() == selectedProvider }
        .filter { it.lastSyncedAt > 0L }
        .groupBy { it.trackerId }
        .mapValues { (_, states) -> states.maxOf { it.lastSyncedAt } }
        .toList()
        .sortedByDescending { it.second }

    Column(modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = DS.Spacing.screenHorizontal, vertical = DS.Spacing.md)) {
            Text("Sync centre", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                "${if (selectedProvider == "ALL") "All services" else providers.firstOrNull { it.first == selectedProvider }?.second ?: "Selected service"} · ${visibleChanges.size} waiting · $failedCount failed · $permanentCount need manual recovery · ${visibleConflicts.size} conflicts",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onSync,
                enabled = readyCount > 0,
                modifier = Modifier.padding(top = DS.Spacing.sm),
            ) {
                Text(if (readyCount > 0) "Sync ready updates · $readyCount" else "No updates ready")
            }
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = DS.Spacing.screenHorizontal, vertical = DS.Spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(DS.Spacing.tight),
        ) {
            TrackerFilterChip(
                selected = selectedPage == "QUEUE",
                onClick = { selectedPage = "QUEUE" },
                label = { Text("Queue · ${snapshot.pendingChanges.size}") },
            )
            TrackerFilterChip(
                selected = selectedPage == "HISTORY",
                onClick = { selectedPage = "HISTORY" },
                label = { Text("History · ${snapshot.syncHistory.size}") },
            )
        }
        if (providers.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = DS.Spacing.screenHorizontal, vertical = DS.Spacing.xs),
                horizontalArrangement = Arrangement.spacedBy(DS.Spacing.tight),
            ) {
                TrackerFilterChip(
                    selected = selectedProvider == "ALL",
                    onClick = { selectedProvider = "ALL" },
                    label = { Text("All services") },
                )
                providers.forEach { (id, name) ->
                    TrackerFilterChip(
                        selected = selectedProvider == id,
                        onClick = { selectedProvider = id },
                        label = { Text(name) },
                    )
                }
            }
        }

        if (selectedPage == "QUEUE" && visibleConflicts.isNotEmpty()) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = DS.Spacing.screenHorizontal, vertical = DS.Spacing.sm),
                verticalArrangement = Arrangement.spacedBy(DS.Spacing.sm),
            ) {
                Text(
                    "Remote changes detected · ${visibleConflicts.size}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.error,
                )
                (if (showAllConflicts) visibleConflicts else visibleConflicts.take(3)).forEach { conflict ->
                    val title = snapshot.entries.firstOrNull { it.id == conflict.entryId }?.title ?: "Unknown title"
                    Column(Modifier.fillMaxWidth().padding(vertical = DS.Spacing.xs)) {
                        Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${conflict.providerName} changed progress, score, status, or dates after the last successful sync.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            "Local edit: ${conflict.localProgress} progress · score ${conflict.localScore}",
                            style = MaterialTheme.typography.labelSmall,
                        )
                        Text(
                            "On service: ${conflict.remoteProgress} progress · score ${conflict.remoteScore}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                        if (conflict.localStatus.isNotBlank() && conflict.remoteStatus.isNotBlank() &&
                            conflict.localStatus != conflict.remoteStatus
                        ) {
                            Text(
                                "Status: ${conflict.localStatus} → ${conflict.remoteStatus}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        if (conflict.localStartedAt != conflict.remoteStartedAt) {
                            Text(
                                "Started: ${relativeDateText(conflict.localStartedAt)} → ${relativeDateText(conflict.remoteStartedAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        if (conflict.localFinishedAt != conflict.remoteFinishedAt) {
                            Text(
                                "Finished: ${relativeDateText(conflict.localFinishedAt)} → ${relativeDateText(conflict.remoteFinishedAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(DS.Spacing.sm),
                        ) {
                            OutlinedButton(
                                onClick = { onKeepLocalConflict(conflict.id) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Keep local edit")
                            }
                            Button(
                                onClick = { onAcceptRemoteConflict(conflict.id) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Use service values")
                            }
                        }
                    }
                    HorizontalDivider()
                }
                if (visibleConflicts.size > 3) {
                    TextButton(onClick = { showAllConflicts = !showAllConflicts }) {
                        Text(
                            if (showAllConflicts) "Show fewer conflicts" else "Show all ${visibleConflicts.size} conflicts",
                        )
                    }
                }
                Text(
                    "Choose Keep local to retain the queued edit, or Accept service to replace the local progress and score. Other services remain unchanged.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (selectedPage == "QUEUE") {
            if (visibleChanges.isEmpty()) {
                Column(
                    Modifier.fillMaxSize().weight(1f).padding(DS.Spacing.xxl),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        when {
                            visibleConflicts.isNotEmpty() -> "Conflicts need attention"
                            snapshot.pendingChanges.isEmpty() -> "Queue is clear"
                            else -> "No updates for this service"
                        },
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        when {
                            visibleConflicts.isNotEmpty() ->
                                "Resolve the remote changes above. No queued updates are waiting for this service."
                            snapshot.pendingChanges.isEmpty() ->
                                "New offline edits will appear here when they need to reach a provider."
                            else -> "Choose another service to view its queued updates."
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
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = DS.Spacing.screenHorizontal, vertical = DS.Spacing.xs),
                    verticalArrangement = Arrangement.spacedBy(DS.Spacing.sm),
                ) {
                    item(key = "queue_summary") {
                        Text(
                            if (selectedProvider == "ALL") {
                                "${visibleChanges.size} queued updates"
                            } else {
                                "${visibleChanges.size} updates for ${providers.firstOrNull { it.first == selectedProvider }?.second ?: "this service"}"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = DS.Spacing.xs, vertical = DS.Spacing.xs),
                        )
                    }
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
                        Column(Modifier.fillMaxWidth().padding(horizontal = DS.Spacing.xs, vertical = DS.Spacing.listItemVertical)) {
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
                            if (!change.permanentFailure && change.lastError != null &&
                                change.nextAttemptAt > System.currentTimeMillis()
                            ) {
                                Text(
                                    "Next attempt: ${java.text.DateFormat.getDateTimeInstance(java.text.DateFormat.MEDIUM, java.text.DateFormat.SHORT).format(java.util.Date(change.nextAttemptAt))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (failureCategory != null) {
                                Text(failureCategory, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                            }
                            change.lastError?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                            if (change.lastError != null) {
                                TextButton(
                                    onClick = {
                                        if (change.permanentFailure) {
                                            onRetryPermanentFailure(change.id)
                                        } else {
                                            onRetryFailure(change.id)
                                        }
                                    },
                                ) {
                                    Text(if (change.permanentFailure) "Retry after fixing issue" else "Retry now")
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
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = DS.Spacing.screenHorizontal, vertical = DS.Spacing.xs),
                verticalArrangement = Arrangement.spacedBy(DS.Spacing.tight),
            ) {
                if (lastSuccessfulByProvider.isNotEmpty()) {
                    item(key = "last_sync_heading") {
                        Text(
                            "Last successful sync by service",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = DS.Spacing.xs, vertical = DS.Spacing.listItemVertical),
                        )
                    }
                    items(lastSuccessfulByProvider, key = { "last_sync_${it.first}" }) { (trackerId, timestamp) ->
                        val providerName = TrackerSource.entries.firstOrNull { it.id == trackerId }?.displayName
                            ?: "Service $trackerId"
                        Column(Modifier.fillMaxWidth().padding(horizontal = DS.Spacing.xs, vertical = DS.Spacing.sm)) {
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
                        "Recent activity · ${visibleHistory.size}",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = DS.Spacing.xs, vertical = DS.Spacing.listItemVertical),
                    )
                }
                item(key = "history_outcome_filter") {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = DS.Spacing.inline),
                        horizontalArrangement = Arrangement.spacedBy(DS.Spacing.tight),
                    ) {
                        listOf("ALL", "SUCCESS", "FAILED").forEach { outcome ->
                            TrackerFilterChip(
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
                        Column(Modifier.fillMaxWidth().padding(vertical = DS.Spacing.xxl)) {
                            Text(
                                if (snapshot.syncHistory.isEmpty()) "No sync activity yet" else "No matching activity",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                if (snapshot.syncHistory.isEmpty()) {
                                    "Successful and failed provider updates will be recorded here. The history is stored locally."
                                } else {
                                    "Try another service or outcome filter to see more sync events."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (snapshot.syncHistory.isNotEmpty() &&
                                (selectedProvider != "ALL" || selectedOutcome != "ALL")
                            ) {
                                TextButton(onClick = {
                                    selectedProvider = "ALL"
                                    selectedOutcome = "ALL"
                                }) {
                                    Text("Clear history filters")
                                }
                            }
                        }
                    }
                } else {
                    items(visibleHistory, key = { it.id }) { item ->
                        Column(Modifier.fillMaxWidth().padding(horizontal = DS.Spacing.inline, vertical = 10.dp)) {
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
                        modifier = Modifier.padding(vertical = DS.Spacing.md),
                    )
                }
            }
        }
    }
}


@Composable
internal fun TrackerProviderWorkspaceScreen(
    capability: TrackerProviderCapabilities,
    snapshot: LocalTrackerSnapshot,
    onManageAccounts: () -> Unit,
    onSync: () -> Unit,
    onProviderSyncChanged: (Long, Boolean) -> Unit,
    onOpenTrackingUrl: (String) -> Unit,
    onUpdateEntry: (String, Double, String, Double, Long) -> Unit,
    onRetryChange: (String) -> Unit,
    onSearchCatalog: suspend (Long, String, Boolean) -> List<TrackerCatalogItem>,
    onAddCatalogEntry: suspend (Long, TrackerCatalogItem, Boolean) -> Unit,
    aniListActions: AniListActions,
    modifier: Modifier = Modifier,
) {
    ProviderMiniAppRouter(
        capability = capability,
        snapshot = snapshot,
        onManageAccounts = onManageAccounts,
        onSync = onSync,
        onProviderSyncChanged = onProviderSyncChanged,
        onOpenTrackingUrl = onOpenTrackingUrl,
        onUpdateEntry = onUpdateEntry,
        onRetryChange = onRetryChange,
        onSearchCatalog = onSearchCatalog,
        onAddCatalogEntry = onAddCatalogEntry,
        aniListActions = aniListActions,
        modifier = modifier,
    )
}
