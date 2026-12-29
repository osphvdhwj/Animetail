package eu.kanade.tachiyomi.ui.discover

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.Icon
import tachiyomi.presentation.core.components.AppIconButton
import eu.kanade.presentation.components.AlertDialog as InWindowAlertDialog
import eu.kanade.presentation.components.PillTab
import eu.kanade.presentation.components.PillTabRow
import eu.kanade.presentation.components.SegmentedPillOption
import eu.kanade.presentation.components.SegmentedPillSwitcher
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import eu.kanade.presentation.design.DS
import tachiyomi.presentation.core.design.LocalNavigationBarOverlayClearance
import eu.kanade.tachiyomi.data.discover.tracking.LocalTrackerEntry
import eu.kanade.tachiyomi.data.discover.tracking.LocalTrackerSnapshot
import eu.kanade.tachiyomi.data.discover.tracking.ProviderTrackingState
import eu.kanade.tachiyomi.data.discover.tracking.TrackerProviderCapabilities
import eu.kanade.tachiyomi.data.track.TrackerManager
import kotlinx.coroutines.delay
import eu.kanade.tachiyomi.data.track.model.AiringEpisode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal data class AniListActions(
    val updateEntry: (Int, Boolean, String?, Int?, Float?, String?, String?, Boolean?) -> Unit,
    val deleteEntry: (Int, Boolean) -> Unit,
    val refresh: () -> Unit,
    val searchRemote: suspend (query: String, isAnime: Boolean) -> List<AniListSearchResult>,
    val addEntry: (mediaId: Int, isAnime: Boolean, status: String) -> Unit,
    val scoreFormat: String = "POINT_100",
    val isRefreshing: Boolean = false,
    val lastSyncAt: Long? = null,
    val syncError: String? = null,
    val airingSchedule: List<AiringEpisode> = emptyList(),
    val openTrackingSettings: () -> Unit = {},
)

data class AniListSearchResult(
    val mediaId: Int,
    val title: String,
    val titleEnglish: String?,
    val coverUrl: String?,
    val format: String?,
    val episodes: Int?,
    val chapters: Int?,
    val year: Int?,
    val airingStatus: String?,
)

private enum class AniListSort(val label: String) { TITLE("Title A–Z"), SCORE("Score high → low"), PROGRESS("Progress high → low") }

private enum class AniListWorkspacePage(val label: String) {
    HOME("Home"),
    LIBRARY("Library"),
    DISCOVER("Discover"),
    PROFILE("Profile"),
}

@Composable
internal fun AniListWorkspace(
    capability: TrackerProviderCapabilities,
    snapshot: LocalTrackerSnapshot,
    actions: AniListActions,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(capability.loggedIn) {
        if (capability.loggedIn) actions.refresh()
    }
    val entries = remember(snapshot.entries) {
        snapshot.entries.mapNotNull { entry ->
            entry.providers.firstOrNull { it.trackerId == TrackerManager.ANILIST }?.let { entry to it }
        }
    }
    var page by rememberSaveable { mutableStateOf(AniListWorkspacePage.HOME) }
    var manga by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var discoverSearchOpen by rememberSaveable { mutableStateOf(false) }
    var sort by rememberSaveable { mutableStateOf(AniListSort.TITLE) }
    var sortOpen by remember { mutableStateOf(false) }
    var overflowOpen by remember { mutableStateOf(false) }

    Column(modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DS.Spacing.screenHorizontal, vertical = DS.Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DS.Spacing.xs),
        ) {
            SegmentedPillSwitcher(
                selectedIndex = if (manga) 1 else 0,
                options = listOf(
                    SegmentedPillOption("Anime", Icons.Outlined.Tv),
                    SegmentedPillOption("Manga", Icons.Outlined.Book),
                ),
                onSelect = { manga = it == 1 },
            )
            Spacer(Modifier.weight(1f))
            if (page != AniListWorkspacePage.PROFILE) {
                AppIconButton(
                    onClick = {
                        if (page == AniListWorkspacePage.DISCOVER) {
                            discoverSearchOpen = true
                        } else {
                            searchOpen = !searchOpen
                            if (!searchOpen) query = ""
                        }
                    },
                ) {
                    Icon(Icons.Outlined.Search, contentDescription = "Search")
                }
            }
            if (page == AniListWorkspacePage.LIBRARY) {
                Box {
                    TextButton(onClick = { sortOpen = true }) { Text("Sort") }
                    DropdownMenu(expanded = sortOpen, onDismissRequest = { sortOpen = false }) {
                        AniListSort.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                onClick = { sort = option; sortOpen = false },
                            )
                        }
                    }
                }
            }
            Box {
                AppIconButton(onClick = { overflowOpen = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "More options")
                }
                DropdownMenu(expanded = overflowOpen, onDismissRequest = { overflowOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Refresh AniList") },
                        onClick = { actions.refresh(); overflowOpen = false },
                        enabled = capability.loggedIn && !actions.isRefreshing,
                    )
                    DropdownMenuItem(
                        text = { Text("Account and statistics") },
                        onClick = { page = AniListWorkspacePage.PROFILE; overflowOpen = false },
                    )
                }
            }
        }
        if (searchOpen && (page == AniListWorkspacePage.HOME || page == AniListWorkspacePage.LIBRARY)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = DS.Spacing.screenHorizontal, vertical = DS.Spacing.xxs),
                singleLine = true,
                placeholder = { Text("Search AniList library") },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        TextButton(onClick = { query = "" }) { Text("Clear") }
                    }
                },
            )
        }
        val pages = AniListWorkspacePage.entries
        PillTabRow(
            tabs = pages.map { PillTab(it.label) },
            selectedIndex = pages.indexOf(page).coerceAtLeast(0),
            onSelect = { page = pages[it] },
        )
        when (page) {
            AniListWorkspacePage.HOME -> AniListHomePage(
                capability = capability,
                entries = entries.filter { (entry, _) -> (entry.mediaType == "MANGA") == manga }
                    .filter { (entry, _) -> query.isBlank() || entry.title.contains(query, true) },
                actions = actions,
                isAnime = !manga,
            )
            AniListWorkspacePage.LIBRARY -> AniListLibraryWorkspace(
                capability = capability,
                entries = entries,
                actions = actions,
                manga = manga,
                query = query,
                sort = sort,
            )
            AniListWorkspacePage.DISCOVER -> AniListDiscoverPage(
                capability = capability,
                entries = entries,
                actions = actions,
                isAnime = !manga,
                showSearch = discoverSearchOpen,
                onSearchChange = { discoverSearchOpen = it },
            )
            AniListWorkspacePage.PROFILE -> AniListProfilePage(
                capability = capability,
                entries = entries,
                actions = actions,
            )
        }
    }
}

@Composable
private fun AniListHomePage(
    capability: TrackerProviderCapabilities,
    entries: List<Pair<LocalTrackerEntry, ProviderTrackingState>>,
    actions: AniListActions,
    isAnime: Boolean,
) {
    if (!capability.loggedIn) {
        Column(
            Modifier.fillMaxSize().padding(DS.Spacing.screenHorizontal),
            verticalArrangement = Arrangement.spacedBy(DS.Spacing.sm),
        ) {
            Text("Connect AniList to see your provider home.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = actions.openTrackingSettings) { Text("Connect AniList") }
        }
        return
    }
    val currentIds = remember(entries) {
        entries.filter { (entry, provider) ->
            entry.mediaType != "MANGA" && isAniListCurrent(provider.status)
        }.map { it.second.remoteId }.toSet()
    }
    val upcoming = remember(actions.airingSchedule, currentIds) {
        val cutoff = System.currentTimeMillis() / 1000L - 1800L
        actions.airingSchedule.filter { it.mediaId in currentIds && it.airingAt >= cutoff }
            .distinctBy { it.mediaId }
            .sortedBy { it.airingAt }
            .take(8)
    }
    val inProgress = entries.filter { (_, provider) -> isAniListCurrent(provider.status) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = DS.Spacing.screenHorizontal, top = DS.Spacing.md, end = DS.Spacing.screenHorizontal, bottom = DS.Spacing.md + LocalNavigationBarOverlayClearance.current),
        verticalArrangement = Arrangement.spacedBy(DS.Spacing.md),
    ) {
        item {
            Text(
                if (isAnime) "AniList anime" else "AniList manga",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                "Your provider library and current progress.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item { AniListStats(entries, actions.scoreFormat) }
        if (isAnime && upcoming.isNotEmpty()) item { AniListAiringSection(upcoming) }
        item {
            Text("In progress", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
        if (inProgress.isEmpty()) {
            item { Text("No titles currently in progress.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(inProgress.take(12), key = { it.first.id }) { (entry, provider) ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = DS.Spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(entry.coverUrl, null, Modifier.size(42.dp, 58.dp))
                    Spacer(Modifier.width(DS.Spacing.sm))
                    Column(Modifier.weight(1f)) {
                        Text(entry.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                        Text(
                            "${provider.status} · ${provider.progress.toInt()} / ${provider.totalUnits}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            }
        }
        if (actions.syncError != null) {
            item { Text("Sync issue: ${actions.syncError}", color = MaterialTheme.colorScheme.error) }
        }
    }
}

@Composable
private fun AniListLibraryWorkspace(
    capability: TrackerProviderCapabilities,
    entries: List<Pair<LocalTrackerEntry, ProviderTrackingState>>,
    actions: AniListActions,
    manga: Boolean,
    query: String,
    sort: AniListSort,
) {
    var status by rememberSaveable { mutableStateOf("ALL") }
    var filterOpen by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<LocalTrackerEntry?>(null) }
    val visible = remember(entries, manga, query, status, sort) {
        val filtered = entries.filter { (entry, provider) ->
            (entry.mediaType == "MANGA") == manga &&
                (query.isBlank() || entry.title.contains(query, true)) &&
                (status == "ALL" || provider.status.equals(status, true))
        }
        when (sort) {
            AniListSort.TITLE -> filtered.sortedBy { it.first.title.lowercase() }
            AniListSort.SCORE -> filtered.sortedByDescending { it.second.score }
            AniListSort.PROGRESS -> filtered.sortedByDescending { it.second.progress }
        }
    }
    Column(Modifier.fillMaxSize().padding(horizontal = DS.Spacing.screenHorizontal)) {
        actions.syncError?.let { error ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = DS.Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Couldn't sync AniList: $error", Modifier.weight(1f), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = actions.refresh, enabled = !actions.isRefreshing) { Text("Retry") }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Box {
                TextButton(onClick = { filterOpen = true }) { Text("Status: $status") }
                DropdownMenu(filterOpen, { filterOpen = false }) {
                    listOf("ALL", "CURRENT", "COMPLETED", "PAUSED", "DROPPED", "PLANNING", "REPEATING").forEach { value ->
                        DropdownMenuItem(
                            text = { Text(value) },
                            onClick = { status = value; filterOpen = false },
                        )
                    }
                }
            }
        }
        if (!capability.loggedIn) {
            Column(
                Modifier.fillMaxSize().padding(vertical = DS.Spacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(DS.Spacing.sm),
            ) {
                Text("Connect AniList to view and manage your lists.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = actions.openTrackingSettings) { Text("Connect AniList") }
            }
        } else if (visible.isEmpty()) {
            Text("No AniList entries", Modifier.padding(vertical = DS.Spacing.xxl))
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                contentPadding = PaddingValues(bottom = DS.Spacing.xl + LocalNavigationBarOverlayClearance.current),
            ) {
                items(visible, key = { it.first.id }) { (entry, provider) ->
                    Row(
                        Modifier.fillMaxWidth().clickable { selected = entry }.padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AsyncImage(entry.coverUrl, null, Modifier.size(48.dp, 66.dp))
                        Spacer(Modifier.width(DS.Spacing.sm))
                        Column(Modifier.weight(1f)) {
                            Text(entry.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                            Text(provider.status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "${provider.progress.toInt()} / ${provider.totalUnits}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(scoreLabel(scoreForFormat(provider.score, actions.scoreFormat), actions.scoreFormat), style = MaterialTheme.typography.labelMedium)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                }
            }
        }
    }
    selected?.let { entry ->
        AniListEditDialog(
            entry,
            actions.scoreFormat,
            { selected = null },
            { status, progress, score, started, finished, isPrivate ->
                val id = entry.providers.first { it.trackerId == TrackerManager.ANILIST }.remoteId.toInt()
                actions.updateEntry(id, entry.mediaType != "MANGA", status, progress, score, started, finished, isPrivate)
                selected = null
            },
            {
                val id = entry.providers.first { it.trackerId == TrackerManager.ANILIST }.remoteId.toInt()
                actions.deleteEntry(id, entry.mediaType != "MANGA")
                selected = null
            },
        )
    }
}

@Composable
private fun AniListDiscoverPage(
    capability: TrackerProviderCapabilities,
    entries: List<Pair<LocalTrackerEntry, ProviderTrackingState>>,
    actions: AniListActions,
    isAnime: Boolean,
    showSearch: Boolean,
    onSearchChange: (Boolean) -> Unit,
) {
    var selected by remember { mutableStateOf<LocalTrackerEntry?>(null) }
    Column(
        Modifier.fillMaxSize().padding(DS.Spacing.screenHorizontal),
        verticalArrangement = Arrangement.spacedBy(DS.Spacing.sm),
    ) {
        Text("Discover on AniList", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text(
            "Search AniList's catalogue and add a result to this account's list.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(onClick = { onSearchChange(true) }, enabled = capability.loggedIn) {
            Text("Search catalogue")
        }
        if (!capability.loggedIn) {
            Text("Connect AniList to search its catalogue.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = actions.openTrackingSettings) { Text("Connect AniList") }
        }
    }
    if (showSearch) {
        AniListRemoteSearchDialog(
            isAnime = isAnime,
            entries = entries,
            actions = actions,
            onOpenEntry = { selected = it; onSearchChange(false) },
            onDismiss = { onSearchChange(false) },
        )
    }
    selected?.let { entry ->
        AniListEditDialog(
            entry,
            actions.scoreFormat,
            { selected = null },
            { status, progress, score, started, finished, isPrivate ->
                val id = entry.providers.first { it.trackerId == TrackerManager.ANILIST }.remoteId.toInt()
                actions.updateEntry(id, entry.mediaType != "MANGA", status, progress, score, started, finished, isPrivate)
                selected = null
            },
            {
                val id = entry.providers.first { it.trackerId == TrackerManager.ANILIST }.remoteId.toInt()
                actions.deleteEntry(id, entry.mediaType != "MANGA")
                selected = null
            },
        )
    }
}

@Composable
private fun AniListProfilePage(
    capability: TrackerProviderCapabilities,
    entries: List<Pair<LocalTrackerEntry, ProviderTrackingState>>,
    actions: AniListActions,
) {
    var profilePage by rememberSaveable { mutableStateOf("OVERVIEW") }
    Column(
        Modifier.fillMaxSize().padding(DS.Spacing.screenHorizontal),
        verticalArrangement = Arrangement.spacedBy(DS.Spacing.md),
    ) {
        if (profilePage != "OVERVIEW") {
            TextButton(onClick = { profilePage = "OVERVIEW" }) { Text("‹ Profile") }
        }
        when (profilePage) {
            "STATISTICS" -> {
                Text("AniList statistics", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                if (capability.loggedIn) AniListStats(entries, actions.scoreFormat)
                else Text("Connect AniList to calculate account statistics.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            "SETTINGS" -> {
                Text("AniList settings", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text(
                    "Authentication and account connection are managed by Animetail's secure Tracker account manager.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(onClick = actions.openTrackingSettings) { Text("Open Tracker settings") }
                if (capability.loggedIn) {
                    OutlinedButton(onClick = actions.refresh, enabled = !actions.isRefreshing) {
                        Text(if (actions.isRefreshing) "Refreshing…" else "Refresh AniList data")
                    }
                }
            }
            else -> {
                Text("AniList profile", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text(
                    if (capability.loggedIn) "Connected account" else "No AniList account connected",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = { profilePage = "STATISTICS" }) { Text("Statistics") }
                TextButton(onClick = { profilePage = "SETTINGS" }) { Text("Settings") }
                actions.lastSyncAt?.let {
                    Text(
                        "Last sync · " + SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(it)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                actions.syncError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Button(onClick = actions.openTrackingSettings) {
                    Text(if (capability.loggedIn) "Manage account" else "Connect AniList")
                }
            }
        }
    }
}

@Composable
private fun AniListRemoteSearchDialog(
    isAnime: Boolean,
    entries: List<Pair<LocalTrackerEntry, ProviderTrackingState>>,
    actions: AniListActions,
    onOpenEntry: (LocalTrackerEntry) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<AniListSearchResult>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var retry by remember { mutableIntStateOf(0) }
    var adding by remember { mutableStateOf<AniListSearchResult?>(null) }
    var addStatus by remember { mutableStateOf("PLANNING") }
    var statusMenu by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    LaunchedEffect(query, isAnime, retry) {
        if (query.isBlank()) {
            results = emptyList()
            error = null
            loading = false
        } else {
            delay(400)
            loading = true
            error = null
            runCatching { actions.searchRemote(query.trim(), isAnime) }
                .onSuccess { results = it }
                .onFailure { error = it.message ?: "Search failed" }
            loading = false
        }
    }

    InWindowAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Search AniList", modifier = Modifier.weight(1f))
                AppIconButton(onClick = onDismiss) { Icon(Icons.Outlined.Close, contentDescription = "Close") }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                    singleLine = true,
                    label = { Text("Search AniList") },
                )
                when {
                    query.isBlank() -> Text("Search AniList", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
                    error != null -> Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(error!!, Modifier.weight(1f), color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = { retry++ }) { Text("Retry") }
                    }
                    results.isEmpty() -> Text("No matches", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    else -> LazyColumn(
                        modifier = Modifier.heightIn(max = 420.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        items(results, key = { it.mediaId }) { result ->
                            val existing = entries.firstOrNull { (entry, provider) ->
                                provider.remoteId == result.mediaId.toLong() &&
                                    (entry.mediaType == "MANGA") != isAnime
                            }?.first
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AsyncImage(result.coverUrl, null, Modifier.size(60.dp, 84.dp))
                                Spacer(Modifier.width(DS.Spacing.sm))
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(result.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Medium)
                                    result.titleEnglish?.let { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall) }
                                    Text(
                                        listOfNotNull(
                                            result.format,
                                            if (isAnime) result.episodes?.let { "$it eps" } else result.chapters?.let { "$it ch" },
                                            result.year?.toString(),
                                            result.airingStatus,
                                        ).joinToString(" · "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (existing != null) {
                                    TextButton(onClick = { onOpenEntry(existing) }) { Text("In list") }
                                } else {
                                    TextButton(onClick = { adding = result; addStatus = "PLANNING" }) { Text("Add") }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .45f))
                        }
                    }
                }
            }
        },
        confirmButton = {},
    )
    adding?.let { result ->
        InWindowAlertDialog(
            onDismissRequest = { adding = null },
            title = { Text("Add to list") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(result.title, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Box {
                        TextButton(onClick = { statusMenu = true }) { Text(addStatus.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }) }
                        DropdownMenu(statusMenu, { statusMenu = false }) {
                            listOf("PLANNING", "CURRENT", "COMPLETED", "PAUSED", "DROPPED").forEach { value ->
                                val label = when (value) {
                                    "PLANNING" -> "Planning"
                                    "CURRENT" -> if (isAnime) "Watching" else "Reading"
                                    "COMPLETED" -> "Completed"
                                    "PAUSED" -> "On Hold"
                                    else -> "Dropped"
                                }
                                DropdownMenuItem(text = { Text(label) }, onClick = { addStatus = value; statusMenu = false })
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    actions.addEntry(result.mediaId, isAnime, addStatus)
                    adding = null
                    onDismiss()
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { adding = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun AniListEditDialog(entry: LocalTrackerEntry, scoreFormat: String, dismiss: () -> Unit, save: (String,Int,Float,String?,String?,Boolean?) -> Unit, delete: () -> Unit) {
    var status by remember(entry.id) { mutableStateOf(entry.status) }
    var progress by remember(entry.id) { mutableStateOf(entry.progress.toInt().toString()) }
    var score by remember(entry.id) { mutableFloatStateOf(scoreForFormat(entry.score,scoreFormat)) }
    var start by remember(entry.id) { mutableStateOf("") }
    var end by remember(entry.id) { mutableStateOf("") }
    var private by remember(entry.id) { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    val anime=entry.mediaType!="MANGA"
    InWindowAlertDialog(onDismissRequest=dismiss,title={Text(entry.title,maxLines=2,overflow=TextOverflow.Ellipsis)},text={
        Column(verticalArrangement=Arrangement.spacedBy(7.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) { AsyncImage(entry.coverUrl,null,Modifier.size(48.dp,66.dp)); Spacer(Modifier.width(DS.Spacing.sm)); Column { Text(if(anime) "AniList · Anime" else "AniList · Manga",style=MaterialTheme.typography.labelMedium); Box { TextButton(onClick={menu=true}) { Text(status) }; DropdownMenu(menu,{menu=false}) { listOf("CURRENT","REPEATING","COMPLETED","PAUSED","DROPPED","PLANNING").forEach { DropdownMenuItem(text={Text(it)},onClick={status=it;menu=false}) } } } } }
            Row(verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(2.dp)) { Text("Progress",Modifier.weight(1f),maxLines=1,overflow=TextOverflow.Ellipsis); TextButton(onClick={progress=((progress.toIntOrNull()?:0)-1).coerceAtLeast(0).toString()}) { Text("−",maxLines=1,softWrap=false) }; OutlinedTextField(progress,{progress=it.filter(Char::isDigit)},Modifier.width(68.dp),singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number)); TextButton(onClick={progress=((progress.toIntOrNull()?:0)+1).toString()}) { Text("+",maxLines=1,softWrap=false) } }
            Row(verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(2.dp)) { Text("Score",Modifier.weight(1f),maxLines=1,overflow=TextOverflow.Ellipsis); TextButton(onClick={score=(score-scoreStep(scoreFormat)).coerceAtLeast(0f)}) { Text("−",maxLines=1,softWrap=false) }; Text(scoreLabel(score,scoreFormat),Modifier.width(48.dp),maxLines=1,softWrap=false); TextButton(onClick={score=(score+scoreStep(scoreFormat)).coerceAtMost(scoreMax(scoreFormat))}) { Text("+",maxLines=1,softWrap=false) } }
            OutlinedTextField(start,{start=it},label={Text("Start date YYYY-MM-DD")},singleLine=true)
            OutlinedTextField(end,{end=it},label={Text("Finish date YYYY-MM-DD")},singleLine=true)
            Row(verticalAlignment=Alignment.CenterVertically) { Checkbox(private,{private=it}); Text("Set private") }
            TextButton(onClick={confirmDelete=true}) { Text("Remove from AniList") }
            val url = "https://anilist.co/" + (if(anime) "anime/" else "manga/") + entry.providers.first { it.trackerId==TrackerManager.ANILIST }.remoteId
            TextButton(onClick={ uriHandler.openUri(url) }) { Text("Open in AniList") }
        }
    },confirmButton={TextButton(onClick={save(status,progress.toIntOrNull()?:0,score,start.takeIf{it.isNotBlank()},end.takeIf{it.isNotBlank()},true.takeIf{private})}) { Text("Save") }},dismissButton={TextButton(onClick=dismiss) { Text("Cancel") }})
    if(confirmDelete) InWindowAlertDialog(onDismissRequest={confirmDelete=false},title={Text("Remove from AniList?")},confirmButton={TextButton(onClick=delete){Text("Remove")}},dismissButton={TextButton(onClick={confirmDelete=false}){Text("Cancel")}})
}
private fun isAniListCurrent(status: String): Boolean = status.equals("CURRENT", true) || status.equals("WATCHING", true) || status.equals("READING", true)

@Composable
private fun AniListSummaryStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AniListStats(entries: List<Pair<LocalTrackerEntry, ProviderTrackingState>>, scoreFormat: String) {
    val scored = entries.map { it.second.score }.filter { it > 0.0 }
    val mean100 = scored.takeIf { it.isNotEmpty() }?.average()?.times(10.0)
    val meanLabel = mean100?.let { value -> when (scoreFormat) {
        "POINT_10" -> "%.0f".format(value / 10.0)
        "POINT_10_DECIMAL" -> "%.1f".format(value / 10.0)
        "POINT_5" -> "%.1f".format(value / 20.0)
        "POINT_3" -> "%.1f".format(value / 100.0 * 3.0)
        else -> "%.1f".format(value)
    } } ?: "—"
    val anime = entries.filter { it.first.mediaType != "MANGA" }
    val manga = entries.filter { it.first.mediaType == "MANGA" }
    val statusCounts = listOf(
        "Watching" to anime.count { isAniListCurrent(it.second.status) },
        "Reading" to manga.count { isAniListCurrent(it.second.status) },
        "Completed" to entries.count { it.second.status.equals("COMPLETED", true) },
        "On Hold" to entries.count { it.second.status.equals("PAUSED", true) || it.second.status.equals("ON_HOLD", true) },
        "Dropped" to entries.count { it.second.status.equals("DROPPED", true) },
        "Planning" to entries.count { it.second.status.equals("PLANNING", true) || it.second.status.equals("PLAN_TO_WATCH", true) || it.second.status.equals("PLAN_TO_READ", true) },
    )
    val bucketCount = when (scoreFormat) { "POINT_5" -> 5; "POINT_3" -> 3; else -> 10 }
    val histogram = List(bucketCount) { 0 }.toMutableList()
    scored.forEach { score -> histogram[((score / 10.0) * bucketCount).toInt().coerceIn(0, bucketCount - 1)]++ }
    val maxBucket = histogram.maxOrNull()?.coerceAtLeast(1) ?: 1
    Column(Modifier.fillMaxWidth().padding(bottom=10.dp), verticalArrangement=Arrangement.spacedBy(6.dp)) {
        Text("Statistics", style=MaterialTheme.typography.titleSmall, fontWeight=FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.spacedBy(DS.Spacing.sm)) {
            AniListSummaryStat("Mean score", meanLabel, Modifier.weight(1f))
            AniListSummaryStat("Entries", entries.size.toString(), Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.spacedBy(DS.Spacing.sm)) {
            AniListSummaryStat("Episodes watched", anime.sumOf { it.second.progress.toInt() }.toString(), Modifier.weight(1f))
            AniListSummaryStat("Chapters read", manga.sumOf { it.second.progress.toInt() }.toString(), Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            statusCounts.chunked(3).forEach { group -> Column(Modifier.weight(1f), verticalArrangement=Arrangement.spacedBy(2.dp)) {
                group.forEach { (label, count) -> Text("$label  $count", style=MaterialTheme.typography.labelSmall, color=MaterialTheme.colorScheme.onSurfaceVariant, maxLines=1, overflow=TextOverflow.Ellipsis) }
            } }
        }
        Row(Modifier.fillMaxWidth().heightIn(min=52.dp), horizontalArrangement=Arrangement.spacedBy(3.dp), verticalAlignment=Alignment.Bottom) {
            histogram.forEachIndexed { index, count -> Column(Modifier.weight(1f), horizontalAlignment=Alignment.CenterHorizontally, verticalArrangement=Arrangement.Bottom) {
                Box(Modifier.fillMaxWidth().height(36.dp), contentAlignment=Alignment.BottomCenter) { Box(Modifier.fillMaxWidth(0.62f).fillMaxHeight(count.toFloat() / maxBucket).background(MaterialTheme.colorScheme.primary.copy(alpha=0.72f))) }
                Text((index + 1).toString(), style=MaterialTheme.typography.labelSmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
            } }
        }
    }
}

@Composable
private fun AniListAiringSection(episodes: List<AiringEpisode>) {
    Column(Modifier.fillMaxWidth().padding(bottom=10.dp), verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Text("Airing", style=MaterialTheme.typography.titleSmall, fontWeight=FontWeight.SemiBold)
        episodes.forEach { episode -> Row(Modifier.fillMaxWidth().padding(vertical=3.dp), verticalAlignment=Alignment.CenterVertically) {
            AsyncImage(episode.coverUrl, null, Modifier.size(38.dp, 52.dp))
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f), verticalArrangement=Arrangement.spacedBy(2.dp)) {
                Text(episode.title, style=MaterialTheme.typography.bodySmall, maxLines=1, overflow=TextOverflow.Ellipsis)
                Text("Episode " + episode.episode, style=MaterialTheme.typography.labelSmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(episode.formatCountdown().removePrefix("Ep " + episode.episode + " "), style=MaterialTheme.typography.labelSmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
        } }
    }
}

private fun scoreMax(f:String)=when(f){"POINT_10","POINT_10_DECIMAL"->10f;"POINT_5"->5f;"POINT_3"->3f;else->100f}
private fun scoreStep(f:String)=if(f=="POINT_10_DECIMAL").5f else 1f
private fun scoreForFormat(s:Double,f:String)=when(f){"POINT_10","POINT_10_DECIMAL"->(s/10.0).toFloat();"POINT_5"->(s/20.0).toFloat();"POINT_3"->(s/100.0*3.0).toFloat();else->(s*10.0).toFloat()}
private fun scoreLabel(s:Float,f:String)=if(f=="POINT_3") listOf("—","😦","😐","😊")[s.toInt().coerceIn(0,3)] else if(f=="POINT_10_DECIMAL") "%.1f".format(s) else s.toInt().toString()
