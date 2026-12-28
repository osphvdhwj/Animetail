package eu.kanade.tachiyomi.ui.discover

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.Navigator
import eu.kanade.presentation.design.DS
import tachiyomi.presentation.core.design.LocalNavigationBarOverlayClearance
import eu.kanade.presentation.more.settings.screen.SettingsTrackingScreen
import eu.kanade.tachiyomi.data.discover.tracking.TrackerProviderCapabilities

private enum class TrackerDestination(val label: String) {
    HOME("Home"), LIBRARY("Library"), DISCOVER("Discover"), PROFILE("Profile")
}

@Composable
internal fun TrackerProductShell(screenModel: TrackingScreenModel, navigator: Navigator) {
    val snapshot by screenModel.trackerLibraryState.collectAsState()
    val capabilities by screenModel.trackerProviderCapabilities.collectAsState()
    val report by screenModel.trackerSyncReport.collectAsState()
    val importing by screenModel.isImportingTrackerAccounts.collectAsState()
    var page by rememberSaveable { mutableStateOf(TrackerDestination.HOME) }
    var profilePage by rememberSaveable { mutableStateOf("MENU") }
    var providerId by rememberSaveable { mutableStateOf<Long?>(null) }

    LaunchedEffect(Unit) {
        screenModel.loadTrackerLibrary()
        TrackingTab.onNavReselectEvent.collect {
            providerId = null
            page = TrackerDestination.HOME
            profilePage = "MENU"
        }
    }
    BackHandler(providerId != null || page != TrackerDestination.HOME || profilePage != "MENU") {
        if (providerId != null) {
            providerId = null
            page = TrackerDestination.PROFILE
            profilePage = "SERVICES"
        } else if (page == TrackerDestination.PROFILE && profilePage != "MENU") {
            profilePage = "MENU"
        } else {
            page = TrackerDestination.HOME
        }
    }

    val provider = capabilities.firstOrNull { it.trackerId == providerId }
    Column(Modifier.fillMaxSize()) {
        TrackerProductHeader(
            providerName = provider?.name,
            page = page,
            onAccounts = {
                if (provider != null) providerId = null
                else {
                    page = TrackerDestination.PROFILE
                    profilePage = "SERVICES"
                }
            },
            onPageSelected = {
                page = it
                if (it == TrackerDestination.PROFILE) profilePage = "MENU"
            },
        )
        HorizontalDivider()
        if (provider != null) {
            TrackerProviderWorkspaceHost(
                screenModel = screenModel,
                navigator = navigator,
                provider = provider,
                snapshot = snapshot,
                modifier = Modifier.weight(1f),
            )
        } else {
            TrackerDestinationContent(
                page = page,
                profilePage = profilePage,
                onProfilePageSelected = { profilePage = it },
                screenModel = screenModel,
                navigator = navigator,
                snapshot = snapshot,
                capabilities = capabilities,
                report = report,
                importing = importing,
                onOpenProvider = { providerId = it },
                onPageSelected = {
                    page = it
                    if (it == TrackerDestination.PROFILE) profilePage = "MENU"
                },
                onOpenProfilePage = { profilePage = it; page = TrackerDestination.PROFILE },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun TrackerProductHeader(
    providerName: String?,
    page: TrackerDestination,
    onAccounts: () -> Unit,
    onPageSelected: (TrackerDestination) -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DS.Spacing.screenHorizontal, vertical = DS.Spacing.sm),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(DS.Spacing.xxs),
            ) {
                Text(
                    if (providerName == null) "TRACKER" else "TRACKING SERVICE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    providerName ?: page.label,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                Text(
                    if (providerName == null) {
                        "Your library and services, together."
                    } else {
                        "Your $providerName workspace"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            TextButton(onClick = onAccounts) {
                Text(if (providerName != null) "Services" else "Accounts")
            }
        }
        if (providerName == null) {
            val destinations = TrackerDestination.entries
            ScrollableTabRow(
                selectedTabIndex = destinations.indexOf(page).coerceAtLeast(0),
                modifier = Modifier.fillMaxWidth(),
                edgePadding = DS.Spacing.screenHorizontal,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                divider = {},
            ) {
                destinations.forEach { destination ->
                    Tab(
                        selected = page == destination,
                        onClick = { onPageSelected(destination) },
                        text = {
                            Text(
                                destination.label,
                                maxLines = 1,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun TrackerProviderWorkspaceHost(
    screenModel: TrackingScreenModel,
    navigator: Navigator,
    provider: TrackerProviderCapabilities,
    snapshot: eu.kanade.tachiyomi.data.discover.tracking.LocalTrackerSnapshot,
    modifier: Modifier,
) {
    val scoreFormat by screenModel.aniListScoreFormat.collectAsState()
    val refreshing by screenModel.aniListRefreshing.collectAsState()
    val lastSyncAt by screenModel.aniListLastSyncAt.collectAsState()
    val syncError by screenModel.aniListSyncError.collectAsState()
    val catalogSearchState by screenModel.catalogSearchState.collectAsState()
    val catalogAddState by screenModel.catalogAddState.collectAsState()
    val airingSchedule by screenModel.airingSchedule.collectAsState()
    val uriHandler = LocalUriHandler.current
    val actions = AniListActions(
        updateEntry = screenModel::updateAniListEntry,
        deleteEntry = screenModel::deleteAniListEntry,
        refresh = screenModel::refreshAniListWorkspace,
        searchRemote = screenModel::searchAniListRemote,
        addEntry = screenModel::addAniListEntry,
        scoreFormat = scoreFormat,
        isRefreshing = refreshing,
        lastSyncAt = lastSyncAt,
        syncError = syncError,
        airingSchedule = airingSchedule,
        openTrackingSettings = { navigator.push(SettingsTrackingScreen) },
    )
    TrackerProviderWorkspaceScreen(
        capability = provider,
        snapshot = snapshot,
        onManageAccounts = { navigator.push(SettingsTrackingScreen) },
        onSync = screenModel::syncPendingTrackerChanges,
        onProviderSyncChanged = screenModel::setTrackerProviderSyncEnabled,
        onOpenTrackingUrl = uriHandler::openUri,
        onUpdateEntry = { id, progress, status, score, trackerId ->
            screenModel.updateOfflineTrackerEntry(id, progress, status, score, targetTrackerIds = setOf(trackerId))
        },
        onRetryChange = screenModel::retryTrackerFailure,
        catalogSearchState = catalogSearchState,
        catalogAddState = catalogAddState,
        onSearchCatalog = screenModel::updateProviderCatalogSearch,
        onAddCatalogEntry = screenModel::addProviderCatalogEntry,
        onClearCatalogAddState = screenModel::clearProviderCatalogAddState,
        aniListActions = actions,
        modifier = modifier,
    )
}

@Composable
private fun TrackerDestinationContent(
    page: TrackerDestination,
    profilePage: String,
    onProfilePageSelected: (String) -> Unit,
    screenModel: TrackingScreenModel,
    navigator: Navigator,
    snapshot: eu.kanade.tachiyomi.data.discover.tracking.LocalTrackerSnapshot,
    capabilities: List<TrackerProviderCapabilities>,
    report: eu.kanade.tachiyomi.data.discover.tracking.TrackerSyncReport,
    importing: Boolean,
    onOpenProvider: (Long) -> Unit,
    onPageSelected: (TrackerDestination) -> Unit,
    onOpenProfilePage: (String) -> Unit,
    modifier: Modifier,
) {
    when (page) {
        TrackerDestination.HOME -> TrackerOverviewScreen(
            snapshot, capabilities, report, importing,
            { onPageSelected(TrackerDestination.LIBRARY) },
            { onOpenProfilePage("SERVICES") },
            { onOpenProfilePage("SYNC") },
            screenModel::importAllTrackerAccounts,
            screenModel::syncPendingTrackerChanges,
            modifier,
        )
        TrackerDestination.LIBRARY -> TrackerLibraryScreen(
            snapshot,
            { title, type, total -> screenModel.addOfflineTrackerEntry(title, type, total) },
            { entry, progress, targets ->
                screenModel.updateOfflineTrackerEntry(
                    entry.id, progress, entry.status, entry.score,
                    entry.startedAt.takeIf { it > 0L },
                    entry.finishedAt.takeIf { it > 0L },
                    targets,
                )
            },
            { entry, status, score, notes, tags ->
                screenModel.saveOfflineTrackerEntry(entry.id, status, score, notes, tags)
            },
            screenModel::removeOfflineTrackerEntry,
            modifier,
        )
        TrackerDestination.DISCOVER -> TrackerProviderDirectory(capabilities, onOpenProvider, modifier)
        TrackerDestination.PROFILE -> TrackerProfileContent(
            profilePage = profilePage,
            onPageSelected = onProfilePageSelected,
            capabilities = capabilities,
            snapshot = snapshot,
            navigator = navigator,
            screenModel = screenModel,
            onOpenProvider = onOpenProvider,
            modifier = modifier,
        )
    }
}

@Composable
private fun TrackerProfileContent(
    profilePage: String,
    onPageSelected: (String) -> Unit,
    capabilities: List<TrackerProviderCapabilities>,
    snapshot: eu.kanade.tachiyomi.data.discover.tracking.LocalTrackerSnapshot,
    navigator: Navigator,
    screenModel: TrackingScreenModel,
    onOpenProvider: (Long) -> Unit,
    modifier: Modifier,
) {
    if (profilePage == "MENU") {
        LazyColumn(
            modifier = modifier.fillMaxSize().padding(horizontal = DS.Spacing.screenHorizontal),
            verticalArrangement = Arrangement.spacedBy(DS.Spacing.xs),
            contentPadding = PaddingValues(top = DS.Spacing.md, bottom = DS.Spacing.md + LocalNavigationBarOverlayClearance.current),
        ) {
            item {
                Text("Tracker profile", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text(
                    "Manage connected services, local sync, statistics and Tracker preferences.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(
                listOf(
                    "SERVICES" to "Connected services",
                    "SYNC" to "Sync center",
                    "STATISTICS" to "Statistics",
                    "SETTINGS" to "Settings",
                ),
            ) { (key, label) ->
                Surface(
                    onClick = { onPageSelected(key) },
                    color = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = DS.Spacing.md),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    ) {
                        Text(label, style = MaterialTheme.typography.titleSmall)
                        Text("›", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    } else {
        Column(modifier.fillMaxSize()) {
            TextButton(
                onClick = { onPageSelected("MENU") },
                modifier = Modifier.padding(horizontal = DS.Spacing.screenHorizontal),
            ) { Text("‹ Profile") }
            when (profilePage) {
                "SERVICES" -> TrackerServicesScreen(
                    capabilities,
                    snapshot,
                    { navigator.push(SettingsTrackingScreen) },
                    screenModel::setTrackerProviderSyncEnabled,
                    onOpenProvider,
                    Modifier.weight(1f),
                )
                "SYNC" -> TrackerSyncScreen(
                    snapshot,
                    screenModel::syncPendingTrackerChanges,
                    screenModel::retryTrackerFailure,
                    screenModel::retryPermanentTrackerFailure,
                    screenModel::keepLocalTrackerConflict,
                    screenModel::acceptRemoteTrackerConflict,
                    Modifier.weight(1f),
                )
                "STATISTICS" -> TrackerStatistics(snapshot, capabilities, Modifier.weight(1f))
                "SETTINGS" -> TrackerSettings(
                    capabilities,
                    { navigator.push(SettingsTrackingScreen) },
                    Modifier.weight(1f),
                )
                else -> Unit
            }
        }
    }
}

@Composable
private fun TrackerProviderDirectory(providers: List<TrackerProviderCapabilities>, onOpen: (Long) -> Unit, modifier: Modifier = Modifier) {
    val catalogProviders = providers.filter { it.supportsCatalogSearch }
    LazyColumn(modifier.fillMaxSize().padding(DS.Spacing.screenHorizontal), verticalArrangement = Arrangement.spacedBy(DS.Spacing.sm), contentPadding = PaddingValues(top = DS.Spacing.sm, bottom = DS.Spacing.sm + LocalNavigationBarOverlayClearance.current)) {
        item {
            Text("Discover provider catalogues", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Choose a service with catalogue search support. Anime and manga options are limited by each provider's adapter capabilities.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (catalogProviders.isEmpty()) {
            item {
                Text(
                    "No connected provider adapter currently exposes catalogue search.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(catalogProviders, key = { it.trackerId }) { item ->
            Surface(onClick = { onOpen(item.trackerId) }, color = MaterialTheme.colorScheme.surfaceContainer, shape = DS.radiusHero) {
                Column(Modifier.fillMaxWidth().padding(DS.Spacing.screenHorizontal)) {
                    Text(item.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text((if (item.loggedIn) "Connected" else "Not connected") + " · " +
                        (if (item.supportsAnime) "Anime " else "") + (if (item.supportsManga) "Manga" else ""),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        if (item.supportsCatalogAdd) "Search and add" else "Search only",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun TrackerStatistics(snapshot: eu.kanade.tachiyomi.data.discover.tracking.LocalTrackerSnapshot, providers: List<TrackerProviderCapabilities>, modifier: Modifier) {
    val entries = snapshot.entries
    val rows = listOf(
        "Watching / reading" to entries.count { it.status.equals("CURRENT", true) || it.status.equals("WATCHING", true) || it.status.equals("READING", true) },
        "Planned" to entries.count { it.status.equals("PLANNING", true) },
        "Completed" to entries.count { it.status.equals("COMPLETED", true) },
        "Paused" to entries.count { it.status.equals("PAUSED", true) },
        "Dropped" to entries.count { it.status.equals("DROPPED", true) },
    )
    Column(modifier.fillMaxSize().padding(DS.Spacing.screenHorizontal)) {
        Text("Your statistics", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(entries.size.toString() + " titles · " + providers.count { it.loggedIn } + " connected services")
        HorizontalDivider(Modifier.padding(vertical = 12.dp))
        rows.forEach { (label, count) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(label)
                Text(count.toString(), fontWeight = FontWeight.Bold)
            }
            LinearProgressIndicator(progress = if (entries.isEmpty()) 0f else count.toFloat() / entries.size, modifier = Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(18.dp))
        Text("Sync activity", style = MaterialTheme.typography.titleMedium)
        Text(snapshot.syncHistory.size.toString() + " events · " + snapshot.pendingChanges.size + " pending · " + snapshot.syncConflicts.size + " conflicts")
    }
}

@Composable
private fun TrackerSettings(providers: List<TrackerProviderCapabilities>, openAccounts: () -> Unit, modifier: Modifier) {
    LazyColumn(modifier.fillMaxSize().padding(DS.Spacing.screenHorizontal), verticalArrangement = Arrangement.spacedBy(DS.Spacing.sm), contentPadding = PaddingValues(bottom = LocalNavigationBarOverlayClearance.current)) {
        item {
            Text("Tracker settings", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Authentication remains in Animetail's secure account manager. Provider sync and capability controls are managed from Services.")
            Button(onClick = openAccounts) { Text("Manage accounts") }
        }
        items(providers, key = { it.trackerId }) { item ->
            Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Text(item.name, style = MaterialTheme.typography.titleMedium)
                Text(item.limitation ?: (if (item.importsFullAccountLibrary) "Full library import" else if (item.importsExistingAnimetailLinks) "Linked-title import" else "No full import declared"),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            HorizontalDivider()
        }
    }
}
