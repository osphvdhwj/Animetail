package eu.kanade.tachiyomi.ui.discover

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import eu.kanade.presentation.components.SegmentedPillOption
import eu.kanade.presentation.components.SegmentedPillSwitcher
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.components.AlertDialog as InWindowAlertDialog
import eu.kanade.presentation.design.DS
import eu.kanade.tachiyomi.data.discover.tracking.*
import eu.kanade.tachiyomi.data.track.TrackerManager

private data class MiniTab(val key: String, val label: String)
private data class MiniSpec(
    val name: String,
    val tagline: String,
    val accent: Color,
    val tabs: List<MiniTab>,
    val intro: String,
    val style: Int = 0,
    val ratings: Boolean = true,
    val privacy: Boolean = false,
)
private fun menu(vararg values: Pair<String, String>) = values.map { MiniTab(it.first, it.second) }
private data class MiniActions(
    val manage: () -> Unit,
    val sync: () -> Unit,
    val toggle: (Long, Boolean) -> Unit,
    val open: (String) -> Unit,
    val edit: (String, Double, String, Double, Long) -> Unit,
    val retry: (String) -> Unit,
    val searchCatalog: suspend (Long, String, Boolean) -> List<TrackerCatalogItem>,
    val addCatalogEntry: suspend (Long, TrackerCatalogItem, Boolean) -> Unit,
)

@Composable
internal fun ProviderMiniAppRouter(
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
    val actions = MiniActions(
        onManageAccounts,
        onSync,
        onProviderSyncChanged,
        onOpenTrackingUrl,
        onUpdateEntry,
        onRetryChange,
        onSearchCatalog,
        onAddCatalogEntry,
    )
    when (capability.trackerId) {
        TrackerManager.ANILIST -> AniListWorkspace(capability, snapshot, aniListActions, modifier)
        TrackerManager.MYANIMELIST -> MyAnimeListApp(capability, snapshot, actions, modifier)
        TrackerManager.KITSU -> KitsuApp(capability, snapshot, actions, modifier)
        TrackerManager.SHIKIMORI -> ShikimoriApp(capability, snapshot, actions, modifier)
        TrackerManager.BANGUMI -> BangumiApp(capability, snapshot, actions, modifier)
        TrackerManager.SIMKL -> SimklApp(capability, snapshot, actions, modifier)
        TrackerManager.TRAKT -> TraktApp(capability, snapshot, actions, modifier)
        TrackerManager.MANGABAKA -> MangaBakaApp(capability, snapshot, actions, modifier)
        TrackerManager.KAVITA -> KavitaApp(capability, snapshot, actions, modifier)
        TrackerManager.JELLYFIN -> JellyfinApp(capability, snapshot, actions, modifier)
        6L -> KomgaApp(capability, snapshot, actions, modifier)
        7L -> MangaUpdatesApp(capability, snapshot, actions, modifier)
        9L -> SuwayomiApp(capability, snapshot, actions, modifier)
        10L -> HikkaApp(capability, snapshot, actions, modifier)
        200L -> TmdbApp(capability, snapshot, actions, modifier)
        else -> GenericProviderApp(capability, snapshot, actions, modifier)
    }
}

@Composable
private fun AniListApp(c: TrackerProviderCapabilities, s: LocalTrackerSnapshot, a: MiniActions, m: Modifier) =
    ProviderMiniApp(c, s, a, m, MiniSpec("AniList", "Discover. Curate. Track.", Color(0xFF02A9FF),
        menu("HOME" to "Home", "ANIME" to "Anime", "MANGA" to "Manga", "STATS" to "Statistics", "ACTIVITY" to "Sync activity", "ACCOUNT" to "Account"),
        "Anime and manga lists, native list statuses, personal scores, dates and private-list metadata where imported.", 1, privacy = true))

@Composable
private fun MyAnimeListApp(c: TrackerProviderCapabilities, s: LocalTrackerSnapshot, a: MiniActions, m: Modifier) =
    ProviderMiniApp(c, s, a, m, MiniSpec("MyAnimeList", "Your anime and manga catalogue.", Color(0xFF2E51A2),
        menu("HOME" to "Home", "ANIME" to "Anime list", "MANGA" to "Manga list", "SCORES" to "Rated", "ACTIVITY" to "Sync activity", "ACCOUNT" to "Account"),
        "Anime and manga lists with MAL status categories and member scores.", 2))

@Composable
private fun KitsuApp(c: TrackerProviderCapabilities, s: LocalTrackerSnapshot, a: MiniActions, m: Modifier) =
    ProviderMiniApp(c, s, a, m, MiniSpec("Kitsu", "Your personal anime and manga space.", Color(0xFFFF6B8A),
        menu("HOME" to "Overview", "ANIME" to "Anime", "MANGA" to "Manga", "RATINGS" to "Ratings", "ACTIVITY" to "Sync activity", "ACCOUNT" to "Account"),
        "Anime and manga library entries, Kitsu status, rating scale, dates and privacy fields where imported.", 3, privacy = true))

@Composable
private fun ShikimoriApp(c: TrackerProviderCapabilities, s: LocalTrackerSnapshot, a: MiniActions, m: Modifier) =
    ProviderMiniApp(c, s, a, m, MiniSpec("Shikimori", "Anime and manga collection.", Color(0xFFE95775),
        menu("HOME" to "My Shikimori", "ANIME" to "Anime", "MANGA" to "Manga", "COLLECTION" to "Collection", "ACTIVITY" to "Sync activity", "ACCOUNT" to "Account"),
        "Anime and manga user-rate lists, status, score and reading/watching dates.", 4))

@Composable
private fun BangumiApp(c: TrackerProviderCapabilities, s: LocalTrackerSnapshot, a: MiniActions, m: Modifier) =
    ProviderMiniApp(c, s, a, m, MiniSpec("Bangumi", "Your personal subject collection.", Color(0xFFF09136),
        menu("HOME" to "Home", "ANIME" to "Anime", "MANGA" to "Manga", "COLLECTION" to "My collection", "ACTIVITY" to "Sync activity", "ACCOUNT" to "Account"),
        "Anime and manga collections with Bangumi's native collection statuses and 0–10 score.", 4))

@Composable
private fun SimklApp(c: TrackerProviderCapabilities, s: LocalTrackerSnapshot, a: MiniActions, m: Modifier) =
    ProviderMiniApp(c, s, a, m, MiniSpec("Simkl", "Everything you watch, in one tracker.", Color(0xFF24B7A5),
        menu("HOME" to "Dashboard", "WATCHING" to "Watching", "COMPLETED" to "Completed", "PLANNING" to "Plan to watch", "MOVIES" to "Movies", "ACCOUNT" to "Account"),
        "Anime, television and movie list imports with watching, plan, completed, paused and not-interested states.", 5))

@Composable
private fun TraktApp(c: TrackerProviderCapabilities, s: LocalTrackerSnapshot, a: MiniActions, m: Modifier) =
    ProviderMiniApp(c, s, a, m, MiniSpec("Trakt", "Your watched shows and movies.", Color(0xFFED1C24),
        menu("HOME" to "Dashboard", "WATCHED" to "Watched", "WATCHLIST" to "Watchlist", "SHOWS" to "Shows", "MOVIES" to "Movies", "ACTIVITY" to "Sync activity", "ACCOUNT" to "Account"),
        "Watched history and watchlist shows/movies are imported. Collection management is not yet exposed.", 5, ratings = false))

@Composable
private fun HikkaApp(c: TrackerProviderCapabilities, s: LocalTrackerSnapshot, a: MiniActions, m: Modifier) =
    ProviderMiniApp(c, s, a, m, MiniSpec("Hikka", "Your anime and manga lists.", Color(0xFF8B6CE8),
        menu("HOME" to "Overview", "ANIME" to "Anime", "MANGA" to "Manga", "WATCHING" to "Watching", "READING" to "Reading", "ACCOUNT" to "Account"),
        "Full anime and manga account-library import, native statuses, progress, scores and dates.", 6))

@Composable
private fun MangaBakaApp(c: TrackerProviderCapabilities, s: LocalTrackerSnapshot, a: MiniActions, m: Modifier) =
    ProviderMiniApp(c, s, a, m, MiniSpec("MangaBaka", "Your manga reading catalogue.", Color(0xFF4C9B72),
        menu("HOME" to "Dashboard", "READING" to "Reading", "PLANNING" to "Plan to read", "COMPLETED" to "Completed", "CONSIDERING" to "Considering", "RATINGS" to "Ratings", "ACCOUNT" to "Account"),
        "Full manga account-library import, incremental library changes, native list statuses and configurable 0–100 ratings.", 7))

@Composable
private fun MangaUpdatesApp(c: TrackerProviderCapabilities, s: LocalTrackerSnapshot, a: MiniActions, m: Modifier) =
    ProviderMiniApp(c, s, a, m, MiniSpec("MangaUpdates", "Manga lists and series information.", Color(0xFF647D9B),
        menu("HOME" to "Home", "READING" to "Reading list", "WISH" to "Wish list", "COMPLETE" to "Complete list", "ON_HOLD" to "On hold", "UNFINISHED" to "Unfinished", "RATINGS" to "Ratings", "ACCOUNT" to "Account"),
        "MangaUpdates list categories, series metadata, authors/artists and member ratings.", 7))

@Composable
private fun SuwayomiApp(c: TrackerProviderCapabilities, s: LocalTrackerSnapshot, a: MiniActions, m: Modifier) =
    ProviderMiniApp(c, s, a, m, MiniSpec("Suwayomi", "Your self-hosted manga library.", Color(0xFFE34B4B),
        menu("HOME" to "Home", "LIBRARY" to "Library", "READING" to "Reading", "UNREAD" to "Unread", "COMPLETED" to "Completed", "ACCOUNT" to "Server"),
        "Source-linked manga progress with unread, reading and completed states. Server/library discovery is not exposed by this tracker adapter.", 7, ratings = false))

@Composable
private fun KomgaApp(c: TrackerProviderCapabilities, s: LocalTrackerSnapshot, a: MiniActions, m: Modifier) =
    ProviderMiniApp(c, s, a, m, MiniSpec("Komga", "Your comics and manga server.", Color(0xFFCB8B45),
        menu("HOME" to "Home", "LIBRARY" to "Library", "READING" to "Reading", "UNREAD" to "Unread", "COMPLETED" to "Read", "ACCOUNT" to "Server"),
        "Komga-linked manga progress and unread/reading/read states. Server shelves and collection management are not exposed by this tracker adapter.", 7, ratings = false))

@Composable
private fun KavitaApp(c: TrackerProviderCapabilities, s: LocalTrackerSnapshot, a: MiniActions, m: Modifier) =
    ProviderMiniApp(c, s, a, m, MiniSpec("Kavita", "Your self-hosted reading server.", Color(0xFF4C82C3),
        menu("HOME" to "Home", "LIBRARY" to "Library", "READING" to "Reading", "UNREAD" to "Unread", "COMPLETED" to "Completed", "ACCOUNT" to "Server"),
        "Kavita-linked manga progress with unread, reading and completed states. Server library browsing is not exposed by this tracker adapter.", 7, ratings = false))

@Composable
private fun JellyfinApp(c: TrackerProviderCapabilities, s: LocalTrackerSnapshot, a: MiniActions, m: Modifier) =
    ProviderMiniApp(c, s, a, m, MiniSpec("Jellyfin", "Your personal media server.", Color(0xFFAA5CC3),
        menu("HOME" to "Home", "LIBRARY" to "Library", "WATCHING" to "In progress", "UNREAD" to "Unplayed", "COMPLETED" to "Played", "ACCOUNT" to "Server"),
        "Source-linked episode progress and unseen/watching/completed states. Server browsing, playback and administration remain in Jellyfin.", 5, ratings = false))

@Composable
private fun TmdbApp(c: TrackerProviderCapabilities, s: LocalTrackerSnapshot, a: MiniActions, m: Modifier) =
    ProviderMiniApp(c, s, a, m, MiniSpec("TMDB", "Your movie and television watchlist.", Color(0xFF01B4E4),
        menu("HOME" to "Home", "WATCHLIST" to "Watchlist", "MOVIES" to "Movies", "SHOWS" to "TV shows", "RATINGS" to "Rated", "ACCOUNT" to "Account"),
        "TMDB search, account watchlist updates and ratings are available. Full remote watchlist import is not implemented.", 5))

@Composable
private fun GenericProviderApp(c: TrackerProviderCapabilities, s: LocalTrackerSnapshot, a: MiniActions, m: Modifier) =
    ProviderMiniApp(c, s, a, m, MiniSpec(c.name, "Your " + c.name + " tracking space.", MaterialTheme.colorScheme.primary,
        menu("HOME" to "Home", "LIBRARY" to "Library", "ACTIVITY" to "Sync activity", "ACCOUNT" to "Account"),
        "Only operations exposed by the current provider integration are available."))

private enum class MiniWorkspacePage(val label: String) {
    HOME("Home"),
    LIBRARY("Library"),
    DISCOVER("Discover"),
    PROFILE("Profile"),
}

@Composable
private fun ProviderMiniApp(
    capability: TrackerProviderCapabilities,
    snapshot: LocalTrackerSnapshot,
    actions: MiniActions,
    modifier: Modifier,
    spec: MiniSpec,
) {
    var page by rememberSaveable(capability.trackerId) { mutableStateOf(MiniWorkspacePage.HOME) }
    var profilePage by rememberSaveable(capability.trackerId) { mutableStateOf("ACCOUNT") }
    var libraryFilter by rememberSaveable(capability.trackerId) { mutableStateOf("LIBRARY") }
    var manga by rememberSaveable(capability.trackerId) {
        mutableStateOf(capability.supportsManga && !capability.supportsAnime)
    }
    var query by rememberSaveable(capability.trackerId) { mutableStateOf("") }
    var searchOpen by rememberSaveable(capability.trackerId) { mutableStateOf(false) }
    var sortMenuOpen by remember { mutableStateOf(false) }
    var overflowMenuOpen by remember { mutableStateOf(false) }
    var sort by rememberSaveable(capability.trackerId) { mutableStateOf("TITLE") }

    val linked = snapshot.entries.mapNotNull { entry ->
        entry.providers.firstOrNull { it.trackerId == capability.trackerId }?.let { provider ->
            val queued = snapshot.pendingChanges.firstOrNull {
                it.entryId == entry.id && it.trackerId == capability.trackerId
            }
            entry to if (queued == null) provider else provider.copy(
                status = queued.status,
                progress = queued.progress,
                score = queued.score,
                startedAt = queued.startedAt,
                finishedAt = queued.finishedAt,
            )
        }
    }
    val pending = snapshot.pendingChanges.count { it.trackerId == capability.trackerId }
    val history = snapshot.syncHistory.filter { it.trackerId == capability.trackerId }.sortedByDescending { it.occurredAt }
    val latestSyncEvent = history.firstOrNull()
    val syncError = latestSyncEvent?.takeIf { it.outcome == "FAILED" }?.error
        ?.takeIf { it.isNotBlank() }
        ?: if (latestSyncEvent?.outcome == "FAILED") "The latest sync failed." else null
    val providerUiState = resolveTrackerProviderUiState(
        isSupported = true,
        isLoggedIn = capability.loggedIn,
        hasEntries = linked.isNotEmpty(),
        syncError = syncError,
    )
    val enabled = linked.any { it.second.syncEnabled }
    val scoped = linked.filter { (entry, _) ->
        (if (manga) entry.mediaType.equals("MANGA", true) else entry.mediaType.equals("ANIME", true)) ||
            (capability.supportsAnime && capability.supportsManga && entry.mediaType.equals("MOVIE", true))
    }
    val filtered = scoped.filter { (entry, _) ->
        query.isBlank() || entry.title.contains(query, true) ||
            entry.alternateTitles.any { it.contains(query, true) } ||
            entry.tags.any { it.contains(query, true) }
    }
    val pageEntries = filtered.filter { (entry, provider) ->
        matchesPage(capability.trackerId, libraryFilter, entry, provider)
    }.let { entries ->
        when (sort) {
            "SCORE" -> entries.sortedByDescending { it.second.score }
            "PROGRESS" -> entries.sortedByDescending { it.second.progress }
            else -> entries.sortedBy { it.first.title.lowercase() }
        }
    }
    val mediaOptions = when {
        capability.supportsAnime && capability.supportsManga -> listOf(
            SegmentedPillOption("Anime", Icons.Outlined.Tv),
            SegmentedPillOption("Manga", Icons.Outlined.Book),
        )
        capability.supportsManga -> listOf(
            SegmentedPillOption("Manga", Icons.Outlined.Book),
        )
        else -> listOf(
            SegmentedPillOption("Anime", Icons.Outlined.Tv),
        )
    }

    Column(modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DS.Spacing.screenHorizontal, vertical = DS.Spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(DS.Spacing.xs),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            SegmentedPillSwitcher(
                selectedIndex = if (capability.supportsAnime && capability.supportsManga) {
                    if (manga) 1 else 0
                } else {
                    0
                },
                options = mediaOptions,
                onSelect = { manga = capability.supportsAnime && capability.supportsManga && it == 1 },
            )
            Spacer(Modifier.weight(1f))
            if (page == MiniWorkspacePage.HOME || page == MiniWorkspacePage.LIBRARY) {
                IconButton(onClick = { searchOpen = !searchOpen; if (!searchOpen) query = "" }) {
                    Icon(Icons.Outlined.Search, contentDescription = "Search")
                }
            }
            if (page == MiniWorkspacePage.LIBRARY) {
                Box {
                    TextButton(onClick = { sortMenuOpen = true }) { Text("Sort") }
                    DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                        listOf("TITLE" to "Title A–Z", "PROGRESS" to "Progress", "SCORE" to "Score").forEach { (key, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = { sort = key; sortMenuOpen = false },
                            )
                        }
                    }
                }
            }
            Box {
                IconButton(onClick = { overflowMenuOpen = true }) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = "More options")
                }
                DropdownMenu(expanded = overflowMenuOpen, onDismissRequest = { overflowMenuOpen = false }) {
                    listOf(
                        "STATISTICS" to "Statistics",
                        "ACTIVITY" to "Sync activity",
                        "SYNC" to "Sync queue",
                        "ACCOUNT" to "Account",
                        "SETTINGS" to "Settings",
                    ).forEach { (key, label) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                profilePage = key
                                page = MiniWorkspacePage.PROFILE
                                overflowMenuOpen = false
                            },
                        )
                    }
                }
            }
        }
        if (searchOpen && (page == MiniWorkspacePage.HOME || page == MiniWorkspacePage.LIBRARY)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = DS.Spacing.screenHorizontal, vertical = DS.Spacing.xxs),
                singleLine = true,
                placeholder = { Text("Search ${spec.name}") },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        TextButton(onClick = { query = "" }) { Text("Clear") }
                    }
                },
            )
        }
        ScrollableTabRow(
            selectedTabIndex = MiniWorkspacePage.entries.indexOf(page),
            modifier = Modifier.fillMaxWidth(),
            edgePadding = DS.Spacing.screenHorizontal,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            divider = {},
        ) {
            MiniWorkspacePage.entries.forEach { destination ->
                Tab(
                    selected = page == destination,
                    onClick = {
                        page = destination
                        if (destination == MiniWorkspacePage.LIBRARY) libraryFilter = "LIBRARY"
                        if (destination == MiniWorkspacePage.PROFILE) profilePage = "ACCOUNT"
                    },
                    text = { Text(destination.label, maxLines = 1, style = MaterialTheme.typography.labelLarge) },
                )
            }
        }
        HorizontalDivider()
        TrackerProviderStateNotice(
            state = providerUiState,
            providerName = spec.name,
            syncError = syncError,
        )
        when (page) {
            MiniWorkspacePage.HOME -> MiniHome(
                spec = spec,
                capability = capability,
                linked = filtered,
                pending = pending,
                history = history,
                isManga = manga,
                actions = actions,
                select = { key ->
                    when (key) {
                        "ACCOUNT" -> { profilePage = "ACCOUNT"; page = MiniWorkspacePage.PROFILE }
                        "ACTIVITY" -> { profilePage = "ACTIVITY"; page = MiniWorkspacePage.PROFILE }
                        "SYNC" -> { profilePage = "SYNC"; page = MiniWorkspacePage.PROFILE }
                        "RATINGS", "SCORES", "STATS", "STATISTICS" -> { profilePage = "STATISTICS"; page = MiniWorkspacePage.PROFILE }
                        else -> {
                            libraryFilter = key
                            page = MiniWorkspacePage.LIBRARY
                        }
                    }
                },
            )
            MiniWorkspacePage.LIBRARY -> MiniLibrary(
                spec = spec,
                capability = capability,
                page = libraryFilter,
                entries = pageEntries,
                actions = actions,
            )
            MiniWorkspacePage.DISCOVER -> MiniDiscover(
                spec = spec,
                capability = capability,
                linked = linked,
                isManga = manga,
                actions = actions,
            )
            MiniWorkspacePage.PROFILE -> {
                if (profilePage == "ACCOUNT") {
                    MiniAccount(spec, capability, linked.size, pending, actions)
                } else {
                    Column(Modifier.fillMaxSize()) {
                        TextButton(
                            onClick = { profilePage = "ACCOUNT" },
                            modifier = Modifier.padding(horizontal = DS.Spacing.screenHorizontal),
                        ) { Text("‹ Profile") }
                        when (profilePage) {
                            "STATISTICS" -> MiniStatistics(spec, capability, filtered)
                            "ACTIVITY" -> MiniActivity(spec, history)
                            "SYNC" -> MiniSync(spec, snapshot, capability, actions.sync, actions.retry)
                            "SETTINGS" -> MiniSettings(spec, capability, linked.size, enabled, pending, actions)
                            else -> MiniAccount(spec, capability, linked.size, pending, actions)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniDiscover(
    spec: MiniSpec,
    capability: TrackerProviderCapabilities,
    linked: List<Pair<LocalTrackerEntry, ProviderTrackingState>>,
    isManga: Boolean,
    actions: MiniActions,
) {
    var query by rememberSaveable(capability.trackerId, isManga) { mutableStateOf("") }
    var results by remember(capability.trackerId, isManga) { mutableStateOf<List<TrackerCatalogItem>>(emptyList()) }
    var selected by remember { mutableStateOf<TrackerCatalogItem?>(null) }
    var searching by remember { mutableStateOf(false) }
    var addingRemoteId by remember { mutableStateOf<Long?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var addError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    if (!trackerCatalogUiPolicy(capability, alreadyLinked = false, isManga = isManga).showSearch) {
        Column(
            Modifier.fillMaxSize().padding(DS.Spacing.screenHorizontal),
            verticalArrangement = Arrangement.spacedBy(DS.Spacing.xs),
        ) {
            Text("Discover ${spec.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                "Catalogue search is not exposed for this media type by this provider's current tracker adapter.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "This page will stay limited to features the integration can actually perform.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    val linkedIds = remember(linked, isManga) {
        linked.asSequence()
            .filter { it.first.mediaType.equals(if (isManga) "MANGA" else "ANIME", true) }
            .map { it.second.remoteId }
            .toSet()
    }

    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = DS.Spacing.screenHorizontal, vertical = DS.Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(DS.Spacing.xs),
        ) {
            Text(
                if (isManga) "Discover manga on ${spec.name}" else "Discover anime on ${spec.name}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                "Searches this provider's own catalogue. No cross-provider fallback is used.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(DS.Spacing.xs),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    label = { Text("Search catalogue") },
                )
                FilledTonalButton(
                    onClick = {
                        scope.launch {
                            searching = true
                            error = null
                            results = emptyList()
                            try {
                                results = actions.searchCatalog(capability.trackerId, query, isManga)
                            } catch (failure: Throwable) {
                                if (failure is CancellationException) throw failure
                                error = when (failure) {
                                    is NotImplementedError, is UnsupportedOperationException ->
                                        "Catalogue search is not exposed by this provider."
                                    else -> failure.message?.takeIf { it.isNotBlank() } ?: "Catalogue search failed."
                                }
                            } finally {
                                searching = false
                            }
                        }
                    },
                    enabled = query.isNotBlank() && !searching,
                ) { Text(if (searching) "Searching…" else "Search") }
            }
            error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
        }

        when {
            searching -> Text(
                "Searching ${spec.name}…",
                modifier = Modifier.padding(horizontal = DS.Spacing.screenHorizontal, vertical = DS.Spacing.sm),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            results.isEmpty() -> if (error == null) Text(
                if (query.isBlank()) "Search the provider catalogue to discover titles."
                else "No catalogue results. Try another title or search again.",
                modifier = Modifier.padding(horizontal = DS.Spacing.screenHorizontal, vertical = DS.Spacing.sm),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            else -> LazyColumn(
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
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        ) {
                            Text(item.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium, maxLines = 2)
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
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                }
            }
        }
    }

    selected?.let { item ->
        val alreadyLinked = item.remoteId in linkedIds
        val catalogUi = trackerCatalogUiPolicy(capability, alreadyLinked, isManga = isManga)
        InWindowAlertDialog(
            onDismissRequest = {
                if (addingRemoteId == null) {
                    selected = null
                    addError = null
                }
            },
            title = { Text(item.title, maxLines = 2) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(DS.Spacing.xs)) {
                    Text((if (isManga) "Manga" else "Anime") + " · ${spec.name}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    if (catalogUi.showAddUnavailable) {
                        Text(
                            "This adapter supports catalogue search but does not expose an account add action. Use Open provider instead.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    addError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    if (catalogUi.showConnectAccount) Text("Connect your ${spec.name} account before adding this title.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                when {
                    alreadyLinked -> TextButton(onClick = { selected = null }) { Text("In library") }
                    catalogUi.showAddUnavailable -> Text("Add unavailable", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    catalogUi.showConnectAccount -> TextButton(onClick = actions.manage) { Text("Connect account") }
                    catalogUi.canAdd -> Button(
                        onClick = {
                            scope.launch {
                                addingRemoteId = item.remoteId
                                addError = null
                                try {
                                    actions.addCatalogEntry(capability.trackerId, item, isManga)
                                    selected = null
                                } catch (failure: Throwable) {
                                    if (failure is CancellationException) throw failure
                                    addError = failure.message?.takeIf { it.isNotBlank() } ?: "The provider could not add this title."
                                } finally {
                                    addingRemoteId = null
                                }
                            }
                        },
                        enabled = addingRemoteId == null,
                    ) { Text(if (addingRemoteId == item.remoteId) "Adding…" else "Add to ${spec.name}") }
                }
            },
            dismissButton = {
                TextButton(onClick = { if (addingRemoteId == null) selected = null }) { Text("Close") }
            },
        )
    }
}

@Composable
private fun MiniHome(
    spec: MiniSpec,
    capability: TrackerProviderCapabilities,
    linked: List<Pair<LocalTrackerEntry, ProviderTrackingState>>,
    pending: Int,
    history: List<TrackerSyncHistoryItem>,
    isManga: Boolean,
    actions: MiniActions,
    select: (String) -> Unit,
) {
    val current = linked.count { category(capability.trackerId, it.first, it.second) == "CURRENT" }
    val planned = linked.count { category(capability.trackerId, it.first, it.second) == "PLANNING" }
    val complete = linked.count { category(capability.trackerId, it.first, it.second) == "COMPLETED" }
    val rated = linked.filter { it.second.score > 0.0 }
    val average = rated.map { it.second.score }.average().takeIf { it.isFinite() } ?: 0.0
    val homeFeed = buildProviderHomeFeed(capability.trackerId, linked)
    val currentEntries = homeFeed.inProgress.take(6)
    val plannedEntries = homeFeed.planned.take(6)
    val recentlyChanged = homeFeed.recentlyChanged
    val topRated = homeFeed.topRated
    val recentlyCompleted = homeFeed.recentlyCompleted
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = DS.Spacing.screenHorizontal, vertical = DS.Spacing.md),
        verticalArrangement = Arrangement.spacedBy(DS.Spacing.md)) {
        item {
            when (spec.style) {
                1 -> Column(verticalArrangement = Arrangement.spacedBy(DS.Spacing.xxs)) {
                    Text("ANILIST", color = spec.accent, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                    Text("Your lists, your pace.", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Text(spec.intro, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                2 -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("My lists", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("A focused view of your connected catalogue.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                3 -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Your Kitsu", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Personal library and member ratings.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                4 -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("My collection", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(spec.intro, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                5 -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Your tracking dashboard", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(spec.intro, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                6 -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Welcome to Hikka", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Anime and manga activity in its own dedicated space.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                else -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Reading dashboard", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(spec.intro, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(DS.Spacing.sm)) {
                Metric("Titles", linked.size.toString(), Modifier.weight(1f), spec.accent)
                Metric("Current", current.toString(), Modifier.weight(1f), spec.accent)
                Metric("Planned", planned.toString(), Modifier.weight(1f), spec.accent)
                Metric("Done", complete.toString(), Modifier.weight(1f), spec.accent)
            }
        }
        if (currentEntries.isNotEmpty()) {
            item {
                Text(
                    "In progress",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            items(currentEntries, key = { "current_${it.first.id}" }) { (entry, provider) ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = DS.Spacing.xs),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(entry.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1)
                        Text(
                            if ((provider.totalUnits.takeIf { it > 0L } ?: entry.totalUnits) > 0L) {
                                "${provider.progress.toInt()} / ${(provider.totalUnits.takeIf { it > 0L } ?: entry.totalUnits)}"
                            } else {
                                "${provider.progress.toInt()} progress"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (provider.trackingUrl.isNotBlank()) {
                        TextButton(onClick = { actions.open(provider.trackingUrl) }) { Text("Open") }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            }
        }
        if (plannedEntries.isNotEmpty()) {
            item {
                Text(
                    if (isManga) "Plan to read" else "Plan to watch",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            items(plannedEntries, key = { "planned_${it.first.id}" }) { (entry, provider) ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = DS.Spacing.xs),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    Text(entry.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                    Text(statusLabel(capability.trackerId, entry, provider), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (recentlyChanged.isNotEmpty()) {
            item { Text("Recently changed", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
            items(recentlyChanged, key = { "changed_${it.first.id}" }) { (entry, provider) ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = DS.Spacing.xs),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(entry.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                        Text(
                            statusLabel(capability.trackerId, entry, provider) + " · " +
                                (if ((provider.totalUnits.takeIf { it > 0L } ?: entry.totalUnits) > 0L) {
                                    "${provider.progress.toInt()} / ${provider.totalUnits.takeIf { it > 0L } ?: entry.totalUnits}"
                                } else {
                                    "${provider.progress.toInt()} progress"
                                }),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (provider.trackingUrl.isNotBlank()) TextButton(onClick = { actions.open(provider.trackingUrl) }) { Text("Open") }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            }
        }
        if (spec.ratings && topRated.isNotEmpty()) {
            item { Text("Top rated", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
            items(topRated, key = { "rated_${it.first.id}" }) { (entry, provider) ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = DS.Spacing.xs),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    Text(entry.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                    Text(String.format("%.1f / 10", provider.score), style = MaterialTheme.typography.labelMedium, color = spec.accent)
                }
            }
        }
        if (recentlyCompleted.isNotEmpty()) {
            item { Text(if (isManga) "Recently finished reading" else "Recently completed", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
            items(recentlyCompleted, key = { "finished_${it.first.id}" }) { (entry, provider) ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = DS.Spacing.xs),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    Text(entry.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                    Text(java.text.DateFormat.getDateInstance().format(java.util.Date(provider.finishedAt)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (history.isNotEmpty()) {
            item {
                Text("Recent sync activity", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            items(history.take(4), key = { "sync_${it.id}" }) { event ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = DS.Spacing.xs),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(event.title, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                        Text(event.status + " · " + event.progress.toInt(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        event.outcome,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (event.outcome == "SUCCESS") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
        if (spec.ratings && rated.isNotEmpty()) {
            item {
                Surface(color = DS.Surface.container(), shape = DS.radiusMedium) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Average score", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(String.format("%.1f / 10", average), style = MaterialTheme.typography.headlineSmall,
                                color = spec.accent, fontWeight = FontWeight.Bold)
                        }
                        Column {
                            Text("Rated titles", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(rated.size.toString(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(DS.Spacing.sm)) {
                OutlinedButton(onClick = actions.manage, modifier = Modifier.weight(1f)) {
                    Text(if (capability.loggedIn) "Account" else "Connect")
                }
                Button(onClick = actions.sync, enabled = pending > 0, modifier = Modifier.weight(1f)) {
                    Text("Sync · " + pending)
                }
            }
        }
        item { Text("Your sections", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        items(spec.tabs.filter { it.key !in setOf("HOME", "ACCOUNT", "ACTIVITY", "SYNC") }) { tab ->
            TextButton(onClick = { select(tab.key) }, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(tab.label, color = MaterialTheme.colorScheme.onSurface)
                    Text("›", color = spec.accent)
                }
            }
            HorizontalDivider()
        }
        item {
            Text(history.count { it.outcome == "SUCCESS" }.toString() + " successful · " +
                history.count { it.outcome == "FAILED" } + " failed syncs",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun Metric(label: String, value: String, modifier: Modifier, accent: Color) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MiniLibrary(
    spec: MiniSpec,
    capability: TrackerProviderCapabilities,
    page: String,
    entries: List<Pair<LocalTrackerEntry, ProviderTrackingState>>,
    actions: MiniActions,
) {
    var selectedStatus by rememberSaveable(capability.trackerId) { mutableStateOf("ALL") }
    var selectedEntry by remember { mutableStateOf<Pair<LocalTrackerEntry, ProviderTrackingState>?>(null) }
    val visibleEntries = entries.filter { (entry, provider) ->
        selectedStatus == "ALL" || category(capability.trackerId, entry, provider) == selectedStatus
    }
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = DS.Spacing.screenHorizontal, vertical = DS.Spacing.sm)) {
            Text(spec.tabs.firstOrNull { it.key == page }?.label ?: spec.name,
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = spec.accent)
            Text(visibleEntries.size.toString() + " titles in this section",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(DS.Spacing.xs),
            ) {
                listOf("ALL", "CURRENT", "PLANNING", "COMPLETED", "PAUSED", "DROPPED", "REPEATING", "WISH", "CONSIDERING").forEach { status ->
                    FilterChip(
                        selected = selectedStatus == status,
                        onClick = { selectedStatus = status },
                        label = { Text(if (status == "ALL") "All" else status.lowercase().replaceFirstChar { it.uppercase() }) },
                    )
                }
            }
        }
        if (visibleEntries.isEmpty()) {
            Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
                Text(
                    if (entries.isEmpty()) "Nothing here yet" else "No titles match this status",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    if (entries.isEmpty()) {
                        if (capability.importsFullAccountLibrary) "Import your " + spec.name + " account library from Tracker services."
                        else "Only titles linked in Animetail are shown. Full account-library import is not exposed by this integration."
                    } else {
                        "Choose All or another status to see more titles."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = DS.Spacing.screenHorizontal, vertical = DS.Spacing.xs)) {
                items(visibleEntries, key = { it.first.id }) { (entry, provider) ->
                    val status = statusLabel(capability.trackerId, entry, provider)
                    val total = provider.totalUnits.takeIf { it > 0L } ?: entry.totalUnits
                    Column(Modifier.fillMaxWidth().padding(vertical = 11.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f).clickable { selectedEntry = entry to provider }) {
                                Text(entry.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(entry.mediaType + " · " + status, style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (spec.ratings && provider.score > 0.0) {
                                Text(String.format("%.1f", provider.score), style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold, color = spec.accent)
                            }
                        }
                        Text(if (total > 0L) provider.progress.toInt().toString() + " / " + total else provider.progress.toInt().toString() + " progress",
                            style = MaterialTheme.typography.labelMedium)
                        if (total > 0L) {
                            LinearProgressIndicator(
                                progress = (provider.progress / total.toDouble()).coerceIn(0.0, 1.0).toFloat(),
                                modifier = Modifier.fillMaxWidth(),
                                color = spec.accent,
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (capability.supportsQueuedUpdates && provider.syncEnabled && total > 0L) {
                                TextButton(onClick = {
                                    val next = (provider.progress - 1.0).coerceAtLeast(0.0)
                                    actions.edit(entry.id, next, if (next == 0.0) "PLANNING" else "CURRENT", entry.score, capability.trackerId)
                                }) { Text("−1") }
                                TextButton(onClick = {
                                    val next = (provider.progress + 1.0).coerceAtMost(total.toDouble())
                                    actions.edit(entry.id, next, if (next >= total) "COMPLETED" else "CURRENT", entry.score, capability.trackerId)
                                }) { Text("+1") }
                                TextButton(onClick = {
                                    actions.edit(entry.id, total.toDouble(), "COMPLETED", entry.score, capability.trackerId)
                                }) { Text("Complete", color = spec.accent) }
                            }
                            Spacer(Modifier.weight(1f))
                            if (provider.trackingUrl.isNotBlank()) {
                                TextButton(onClick = { actions.open(provider.trackingUrl) }) { Text("Open website", color = spec.accent) }
                            }
                        }
                        if (provider.isPrivate && spec.privacy) {
                            Text("Private entry", style = MaterialTheme.typography.labelSmall, color = spec.accent)
                        }
                        if (!provider.syncEnabled) {
                            Text("Sync paused for this provider.", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    } 
    selectedEntry?.let { (entry, provider) ->
        val total = provider.totalUnits.takeIf { it > 0L } ?: entry.totalUnits
        InWindowAlertDialog(
            onDismissRequest = { selectedEntry = null },
            title = { Text(entry.title, maxLines = 2) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(DS.Spacing.xs)) {
                    Text(entry.mediaType + " · " + statusLabel(capability.trackerId, entry, provider))
                    Text(
                        if (total > 0L) "${provider.progress.toInt()} / $total progress" else "${provider.progress.toInt()} progress",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (provider.score > 0.0) Text("Score · ${provider.score}")
                    if (entry.alternateTitles.isNotEmpty()) {
                        Text("Also known as · " + entry.alternateTitles.joinToString(" · "))
                    }
                    if (entry.tags.isNotEmpty()) {
                        Text("Tags · " + entry.tags.joinToString(" · "))
                    }
                    if (entry.notes.isNotBlank()) Text(entry.notes)
                    Text(
                        if (provider.syncEnabled) "Provider sync is enabled." else "Provider sync is paused.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                Column(verticalArrangement = Arrangement.spacedBy(DS.Spacing.xxs)) {
                    if (capability.supportsQueuedUpdates && provider.syncEnabled && total > 0L) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(DS.Spacing.xxs),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        ) {
                            TextButton(
                                onClick = {
                                    val next = (provider.progress - 1.0).coerceAtLeast(0.0)
                                    actions.edit(
                                        entry.id,
                                        next,
                                        if (next == 0.0) "PLANNING" else "CURRENT",
                                        provider.score,
                                        capability.trackerId,
                                    )
                                },
                                enabled = provider.progress > 0.0,
                            ) { Text("−1") }
                            TextButton(
                                onClick = {
                                    val next = (provider.progress + 1.0).coerceAtMost(total.toDouble())
                                    actions.edit(
                                        entry.id,
                                        next,
                                        if (next >= total) "COMPLETED" else "CURRENT",
                                        provider.score,
                                        capability.trackerId,
                                    )
                                },
                                enabled = provider.progress < total,
                            ) { Text("+1") }
                            TextButton(
                                onClick = {
                                    actions.edit(
                                        entry.id,
                                        total.toDouble(),
                                        "COMPLETED",
                                        provider.score,
                                        capability.trackerId,
                                    )
                                },
                                enabled = provider.progress < total ||
                                    category(capability.trackerId, entry, provider) != "COMPLETED",
                            ) { Text("Mark complete") }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(DS.Spacing.xxs)) {
                        if (provider.trackingUrl.isNotBlank()) {
                            TextButton(onClick = { actions.open(provider.trackingUrl); selectedEntry = null }) {
                                Text("Open provider")
                            }
                        }
                        TextButton(onClick = { selectedEntry = null }) { Text("Close") }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedEntry = null }) { Text("Close") }
            },
        )
    }

}

@Composable
private fun MiniStatistics(
    spec: MiniSpec,
    capability: TrackerProviderCapabilities,
    entries: List<Pair<LocalTrackerEntry, ProviderTrackingState>>,
) {
    val rated = entries.filter { it.second.score > 0.0 }.sortedByDescending { it.second.score }
    val average = rated.map { it.second.score }.average().takeIf { it.isFinite() } ?: 0.0
    val current = entries.count { category(capability.trackerId, it.first, it.second) == "CURRENT" }
    val planned = entries.count { category(capability.trackerId, it.first, it.second) == "PLANNING" }
    val completed = entries.count { category(capability.trackerId, it.first, it.second) == "COMPLETED" }
    val paused = entries.count { category(capability.trackerId, it.first, it.second) == "PAUSED" }
    val progress = entries.sumOf { it.second.progress.toInt() }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = DS.Spacing.screenHorizontal, vertical = DS.Spacing.md), verticalArrangement = Arrangement.spacedBy(DS.Spacing.sm)) {
        item {
            Text("Statistics", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text(
                entries.size.toString() + " linked titles · " + progress + " total progress",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(DS.Spacing.sm)) {
                Metric("Current", current.toString(), Modifier.weight(1f), spec.accent)
                Metric("Planned", planned.toString(), Modifier.weight(1f), spec.accent)
                Metric("Done", completed.toString(), Modifier.weight(1f), spec.accent)
                Metric("Paused", paused.toString(), Modifier.weight(1f), spec.accent)
            }
            Text(
                rated.size.toString() + " rated titles · Average " + String.format("%.1f", average) + " / 10",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text("Highest rated", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
        if (rated.isEmpty()) item { Text("No scores have been imported for this account yet.") }
        items(rated, key = { it.first.id }) { (entry, provider) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text(entry.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(entry.mediaType, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(String.format("%.1f / 10", provider.score), style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold, color = spec.accent)
            }
            HorizontalDivider()
        }
    }
}

@Composable
private fun MiniActivity(spec: MiniSpec, history: List<TrackerSyncHistoryItem>) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = DS.Spacing.screenHorizontal, vertical = DS.Spacing.md), verticalArrangement = Arrangement.spacedBy(DS.Spacing.sm)) {
        item {
            Text("Animetail sync activity", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = spec.accent)
            Text("This is Animetail's local sync audit trail, not the provider website's social activity feed.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (history.isEmpty()) item { Text("No sync activity has been recorded.") }
        items(history, key = { it.id }) { event ->
            Column(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(event.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(event.outcome, style = MaterialTheme.typography.labelSmall,
                        color = if (event.outcome == "SUCCESS") spec.accent else MaterialTheme.colorScheme.error)
                }
                Text(event.mediaType + " · " + event.status + " · " + event.progress.toInt() + " progress",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                event.error?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error) }
                Text(java.text.DateFormat.getDateTimeInstance().format(java.util.Date(event.occurredAt)),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            HorizontalDivider()
        }
    }
}

@Composable
private fun MiniSync(
    spec: MiniSpec,
    snapshot: LocalTrackerSnapshot,
    capability: TrackerProviderCapabilities,
    onSync: () -> Unit,
    onRetry: (String) -> Unit,
) {
    val pending = snapshot.pendingChanges.filter { it.trackerId == capability.trackerId }
    val retryable = pending.count { !it.permanentFailure }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = DS.Spacing.screenHorizontal, vertical = DS.Spacing.md), verticalArrangement = Arrangement.spacedBy(DS.Spacing.sm)) {
        item {
            Text("Sync queue", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = spec.accent)
            Text(
                pending.size.toString() + " queued · " + retryable + " ready to sync · " +
                    (pending.size - retryable) + " need manual retry",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onSync, enabled = retryable > 0, modifier = Modifier.fillMaxWidth()) {
                Text("Sync ready changes")
            }
        }
        if (pending.isEmpty()) item { Text("Everything is up to date.") }
        items(pending, key = { it.id }) { change ->
            Column(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
                Text(snapshot.entries.firstOrNull { it.id == change.entryId }?.title ?: "Removed title",
                    style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(change.status + " · " + change.progress.toInt() + " progress · " + change.attempts + " attempts",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                change.lastError?.let { error ->
                    Text(error, color = MaterialTheme.colorScheme.error)
                    OutlinedButton(onClick = { onRetry(change.id) }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (change.permanentFailure) "Retry after fixing issue" else "Retry this change")
                    }
                }
                if (change.permanentFailure && change.lastError == null) {
                    Text("This change needs manual recovery.", color = MaterialTheme.colorScheme.error)
                    OutlinedButton(onClick = { onRetry(change.id) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Retry this change")
                    }
                }
            }
            HorizontalDivider()
        }
    }
}

@Composable
private fun MiniSettings(
    spec: MiniSpec,
    capability: TrackerProviderCapabilities,
    linked: Int,
    enabled: Boolean,
    pending: Int,
    actions: MiniActions,
) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = DS.Spacing.screenHorizontal, vertical = DS.Spacing.md),
        verticalArrangement = Arrangement.spacedBy(DS.Spacing.md),
    ) {
        item {
            Text(spec.name + " settings", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text(
                "Provider-specific controls exposed by the current integration.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text("Enable provider sync", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (enabled) "Offline edits can be sent to this account." else "Updates are paused for this provider.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = { actions.toggle(capability.trackerId, it) },
                    enabled = linked > 0,
                )
            }
        }
        item {
            OutlinedButton(onClick = actions.sync, enabled = pending > 0, modifier = Modifier.fillMaxWidth()) {
                Text("Sync pending changes · " + pending)
            }
        }
        item {
            Text("Integration capabilities", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            CapabilityLine("Anime", capability.supportsAnime)
            CapabilityLine("Manga", capability.supportsManga)
            CapabilityLine("Full account-library import", capability.importsFullAccountLibrary)
            CapabilityLine("Queued updates", capability.supportsQueuedUpdates)
            capability.limitation?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun MiniAccount(
    spec: MiniSpec,
    capability: TrackerProviderCapabilities,
    linked: Int,
    pending: Int,
    actions: MiniActions,
) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = DS.Spacing.screenHorizontal, vertical = DS.Spacing.md), verticalArrangement = Arrangement.spacedBy(DS.Spacing.md)) {
        item {
            Text(spec.name + " account", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = spec.accent)
            Text("Account connection and integration access for this provider.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Surface(color = DS.Surface.container(), shape = DS.radiusMedium) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(if (capability.loggedIn) "Connected" else "Not connected", style = MaterialTheme.typography.titleMedium)
                    Text(linked.toString() + " linked titles · " + pending + " pending changes",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick = actions.manage, modifier = Modifier.fillMaxWidth()) {
                        Text(if (capability.loggedIn) "Manage account / login" else "Connect " + spec.name)
                    }
                }
            }
        }
        item {
            Text("Integration capabilities", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            CapabilityLine("Anime", capability.supportsAnime)
            CapabilityLine("Manga", capability.supportsManga)
            CapabilityLine("Full account-library import", capability.importsFullAccountLibrary)
            CapabilityLine("Queued updates", capability.supportsQueuedUpdates)
            capability.limitation?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            Text(spec.intro, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item {
            Text("Controls are shown only when Animetail's provider adapter exposes the capability. Website-only features without a supported API are not presented as working controls.",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CapabilityLine(label: String, supported: Boolean) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(if (supported) "Supported" else "Not exposed", style = MaterialTheme.typography.labelMedium,
            color = if (supported) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun matchesPage(id: Long, page: String, entry: LocalTrackerEntry, provider: ProviderTrackingState): Boolean {
    val state = category(id, entry, provider)
    val url = provider.trackingUrl.lowercase()
    return when (page) {
        "ANIME" -> entry.mediaType.equals("ANIME", true)
        "MANGA" -> entry.mediaType.equals("MANGA", true)
        "SHOWS" -> entry.mediaType.equals("ANIME", true) && !url.contains("/movies/") && !url.contains("/movie/")
        "MOVIES" -> url.contains("/movies/") || url.contains("/movie/") || entry.mediaType.equals("MOVIE", true)
        "WATCHED" -> state in setOf("CURRENT", "COMPLETED", "REPEATING") || provider.progress > 0
        "WATCHING" -> state == "CURRENT"
        "READING" -> state == "CURRENT" || state == "REPEATING"
        "UNREAD", "PLANNING", "WATCHLIST" -> state == "PLANNING"
        "COMPLETED", "COMPLETE" -> state == "COMPLETED"
        "ON_HOLD" -> state == "PAUSED"
        "UNFINISHED" -> state == "DROPPED"
        "WISH" -> state == "WISH"
        "CONSIDERING" -> state == "CONSIDERING"
        "RATINGS", "SCORES" -> provider.score > 0.0
        "COLLECTION", "LIBRARY" -> true
        else -> true
    }
}

private fun category(id: Long, entry: LocalTrackerEntry, provider: ProviderTrackingState): String {
    val raw = provider.status.trim().uppercase()
    when (raw) {
        "CURRENT", "WATCHING", "READING" -> return "CURRENT"
        "PLANNING", "PLAN TO WATCH", "PLAN TO READ", "UNSEEN", "UNREAD" -> return "PLANNING"
        "COMPLETED", "COMPLETE", "READ" -> return "COMPLETED"
        "PAUSED", "ON HOLD", "HOLD" -> return "PAUSED"
        "DROPPED", "UNFINISHED" -> return "DROPPED"
        "REPEATING", "REWATCHING", "REREADING" -> return "REPEATING"
        "WISH LIST" -> return "WISH"
        "CONSIDERING" -> return "CONSIDERING"
    }
    val code = raw.toLongOrNull() ?: return entry.status.uppercase()
    return when (id) {
        TrackerManager.ANILIST -> when (code) { 1L,11L -> "CURRENT"; 5L,15L -> "PLANNING"; 2L -> "COMPLETED"; 3L -> "PAUSED"; 4L -> "DROPPED"; 6L,16L -> "REPEATING"; else -> "UNKNOWN" }
        TrackerManager.MYANIMELIST -> when (code) { 1L,11L -> "CURRENT"; 6L,16L -> "PLANNING"; 2L -> "COMPLETED"; 3L -> "PAUSED"; 4L -> "DROPPED"; 7L,17L -> "REPEATING"; else -> "UNKNOWN" }
        TrackerManager.KITSU -> when (code) { 1L,11L -> "CURRENT"; 5L,15L -> "PLANNING"; 2L -> "COMPLETED"; 3L -> "PAUSED"; 4L -> "DROPPED"; else -> "UNKNOWN" }
        TrackerManager.SHIKIMORI -> when (code) { 1L -> "CURRENT"; 5L -> "PLANNING"; 2L -> "COMPLETED"; 3L -> "PAUSED"; 4L -> "DROPPED"; 6L -> "REPEATING"; else -> "UNKNOWN" }
        TrackerManager.BANGUMI -> when (code) { 3L -> "CURRENT"; 1L -> "PLANNING"; 2L -> "COMPLETED"; 4L -> "PAUSED"; 5L -> "DROPPED"; else -> "UNKNOWN" }
        TrackerManager.SIMKL, TrackerManager.TRAKT -> when (code) { 1L -> "CURRENT"; 5L -> "PLANNING"; 2L -> "COMPLETED"; 3L -> "PAUSED"; 4L -> "DROPPED"; else -> "UNKNOWN" }
        TrackerManager.MANGABAKA -> when (code) { 1L -> "CURRENT"; 5L -> "PLANNING"; 2L -> "COMPLETED"; 3L -> "PAUSED"; 4L -> "DROPPED"; 6L -> "REPEATING"; 7L -> "CONSIDERING"; else -> "UNKNOWN" }
        7L -> when (code) { 0L -> "CURRENT"; 1L -> "WISH"; 2L -> "COMPLETED"; 3L -> "DROPPED"; 4L -> "PAUSED"; else -> "UNKNOWN" }
        6L,8L,9L,TrackerManager.JELLYFIN -> when (code) { 1L -> "PLANNING"; 2L -> "CURRENT"; 3L -> "COMPLETED"; else -> "UNKNOWN" }
        10L -> when (code) { 0L -> "CURRENT"; 4L -> "PLANNING"; 1L -> "COMPLETED"; 2L -> "PAUSED"; 3L -> "DROPPED"; 5L -> "REPEATING"; else -> "UNKNOWN" }
        200L -> when (code) { 11L -> "CURRENT"; 15L -> "PLANNING"; 2L -> "COMPLETED"; 3L -> "PAUSED"; 4L -> "DROPPED"; 16L -> "REPEATING"; else -> "UNKNOWN" }
        else -> entry.status.uppercase()
    }
}

internal data class ProviderHomeFeed(
    val inProgress: List<Pair<LocalTrackerEntry, ProviderTrackingState>>,
    val planned: List<Pair<LocalTrackerEntry, ProviderTrackingState>>,
    val recentlyChanged: List<Pair<LocalTrackerEntry, ProviderTrackingState>>,
    val topRated: List<Pair<LocalTrackerEntry, ProviderTrackingState>>,
    val recentlyCompleted: List<Pair<LocalTrackerEntry, ProviderTrackingState>>,
)

/**
 * Builds provider Home sections from imported account data.
 *
 * Sync timestamps are deliberately excluded from "Recently changed": syncing an old title
 * must not make it look like new provider activity or promote it above the alphabetical
 * In progress list.
 */
internal fun buildProviderHomeFeed(
    trackerId: Long,
    linked: List<Pair<LocalTrackerEntry, ProviderTrackingState>>,
): ProviderHomeFeed {
    val byTitle = compareBy<Pair<LocalTrackerEntry, ProviderTrackingState>> { it.first.title.lowercase() }
    return ProviderHomeFeed(
        inProgress = linked
            .filter { category(trackerId, it.first, it.second) == "CURRENT" }
            .sortedWith(byTitle),
        planned = linked
            .filter { category(trackerId, it.first, it.second) == "PLANNING" }
            .sortedWith(byTitle),
        recentlyChanged = linked
            .sortedWith(
                compareByDescending<Pair<LocalTrackerEntry, ProviderTrackingState>> { it.first.modifiedAt }
                    .thenBy { it.first.title.lowercase() },
            )
            .take(5),
        topRated = linked
            .filter { it.second.score > 0.0 }
            .sortedWith(
                compareByDescending<Pair<LocalTrackerEntry, ProviderTrackingState>> { it.second.score }
                    .thenBy { it.first.title.lowercase() },
            )
            .take(5),
        recentlyCompleted = linked
            .filter { category(trackerId, it.first, it.second) == "COMPLETED" && it.second.finishedAt > 0L }
            .sortedWith(
                compareByDescending<Pair<LocalTrackerEntry, ProviderTrackingState>> { it.second.finishedAt }
                    .thenBy { it.first.title.lowercase() },
            )
            .take(5),
    )
}

private fun statusLabel(id: Long, entry: LocalTrackerEntry, provider: ProviderTrackingState): String =
    when (category(id, entry, provider)) {
        "CURRENT" -> if (entry.mediaType.equals("MANGA", true)) "Reading" else "Watching"
        "PLANNING" -> if (entry.mediaType.equals("MANGA", true)) "Plan to read" else "Plan to watch"
        "COMPLETED" -> "Completed"
        "PAUSED" -> "On hold"
        "DROPPED" -> "Dropped"
        "REPEATING" -> if (entry.mediaType.equals("MANGA", true)) "Rereading" else "Rewatching"
        "WISH" -> "Wish list"
        "CONSIDERING" -> "Considering"
        else -> entry.status.lowercase().replaceFirstChar { it.uppercase() }
    }
