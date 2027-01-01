package eu.kanade.tachiyomi.ui.download.library

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import tachiyomi.presentation.core.components.material.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import tachiyomi.presentation.core.components.AppIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import coil3.compose.AsyncImage
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.components.FloatingTopBarPill
import eu.kanade.presentation.util.Screen as VoyagerScreen
import eu.kanade.tachiyomi.ui.download.library.domain.DownloadSort
import eu.kanade.tachiyomi.ui.download.library.domain.filterAndSortTitles
import eu.kanade.tachiyomi.ui.download.library.domain.largestDownloads
import eu.kanade.tachiyomi.ui.download.library.domain.occupiedBytes
import eu.kanade.tachiyomi.ui.download.library.domain.storageUsage
import eu.kanade.tachiyomi.ui.download.library.domain.sourcesOf
import eu.kanade.tachiyomi.ui.download.library.model.DownloadCatalog
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedTitle
import eu.kanade.tachiyomi.ui.download.library.model.DownloadsState
import java.text.Collator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.design.AppearanceSurfaceCategory
import tachiyomi.presentation.core.design.LocalAppearanceSurfaceCategory

/** Voyager entry point for the Downloads Library. */
data class DownloadsLibraryScreen(val anime: Boolean) : VoyagerScreen() {
    @Composable
    override fun Content() {
        DownloadedTitlesScreen(initialAnime = anime)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DownloadedTitlesScreen(
    initialAnime: Boolean,
    embeddedAnime: Boolean? = null,
) {
    val viewModel = metroViewModel<DownloadedTitlesViewModel>()
    val navigator = LocalNavigator.currentOrThrow
    var anime by rememberSaveable { mutableStateOf(embeddedAnime ?: initialAnime) }
    LaunchedEffect(embeddedAnime) {
        if (embeddedAnime != null) anime = embeddedAnime
    }
    var query by rememberSaveable { mutableStateOf("") }
    var sort by rememberSaveable { mutableStateOf(DownloadSort.Title) }
    var sortExpanded by remember { mutableStateOf(false) }
    var inLibrary by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var sourceId by rememberSaveable { mutableStateOf<Long?>(null) }
    var selectedIds by rememberSaveable(anime) { mutableStateOf(emptySet<Long>()) }
    var confirmDelete by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val state by viewModel.titles(anime).collectAsStateWithLifecycle()
    BackHandler(selectedIds.isNotEmpty()) { selectedIds = emptySet() }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            if (embeddedAnime != null) return@Scaffold
            CompositionLocalProvider(
                LocalAppearanceSurfaceCategory provides AppearanceSurfaceCategory.TOP_BAR,
            ) {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                title = {
                    FloatingTopBarPill {
                        Text(if (selectedIds.isEmpty()) "Downloads Library" else "${selectedIds.size} selected")
                    }
                },
                navigationIcon = {
                    AppIconButton(onClick = {
                        if (selectedIds.isNotEmpty()) selectedIds = emptySet() else navigator.pop()
                    }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = if (selectedIds.isEmpty()) "Back" else "Clear selection")
                    }
                },
                actions = {
                    if (selectedIds.isNotEmpty()) {
                        TextButton(onClick = { confirmDelete = true }) { Text("Delete") }
                        TextButton(onClick = { selectedIds = emptySet() }) { Text("Cancel") }
                    } else {
                        AppIconButton(onClick = { viewModel.refresh(anime) }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh downloads")
                        }
                    }
                },
            )
            }
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (embeddedAnime == null) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = anime,
                        onClick = { anime = true; query = ""; sourceId = null },
                        label = { Text("Anime") },
                        leadingIcon = { Icon(Icons.Outlined.VideoLibrary, null, Modifier.size(18.dp)) },
                    )
                    FilterChip(
                        selected = !anime,
                        onClick = { anime = false; query = ""; sourceId = null },
                        label = { Text("Manga") },
                        leadingIcon = { Icon(Icons.Outlined.Book, null, Modifier.size(18.dp)) },
                    )
                }
            }
            if (embeddedAnime != null && selectedIds.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("${selectedIds.size} selected", modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                    TextButton(onClick = { confirmDelete = true }) { Text("Delete") }
                    TextButton(onClick = { selectedIds = emptySet() }) { Text("Cancel") }
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                singleLine = true,
                label = { Text("Search titles and sources") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        TextButton(onClick = { query = "" }) { Text("Clear") }
                    }
                },
            )

            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Sort by", style = MaterialTheme.typography.labelLarge)
                Box {
                    TextButton(onClick = { sortExpanded = true }) { Text(sort.label) }
                    DropdownMenu(
                        expanded = sortExpanded,
                        onDismissRequest = { sortExpanded = false },
                    ) {
                        DownloadSort.entries.forEach { choice ->
                            DropdownMenuItem(
                                text = { Text(choice.label) },
                                onClick = { sort = choice; sortExpanded = false },
                            )
                        }
                    }
                }
            }

            when (val result = state) {
                DownloadsState.Loading -> Box(
                    Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center,
                ) { CircularProgressIndicator() }

                DownloadsState.Failed -> Column(
                    Modifier.fillMaxWidth().weight(1f).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text("Couldn't load downloaded titles.")
                    Button(onClick = viewModel::retry) { Text("Retry") }
                }

                is DownloadsState.Ready -> {
                    LaunchedEffect(result.data.titles, anime) {
                        val availableIds = result.data.titles.mapTo(mutableSetOf()) { it.id }
                        selectedIds = selectedIds.intersect(availableIds)
                    }
                    DownloadedTitleCatalog(
                        catalog = result.data,
                        anime = anime,
                        query = query,
                        sort = sort,
                        inLibrary = inLibrary,
                        onLibraryFilter = { inLibrary = it },
                        sourceId = sourceId,
                        onSourceFilter = { sourceId = it },
                        selectedIds = selectedIds,
                        onToggleSelection = { id ->
                            selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
                        },
                        onOpenTitle = { id -> navigator.push(DownloadedTitleDetailScreen(anime, id)) },
                    )
                }
            }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete downloaded titles?") },
            text = {
                Text("Permanently delete all downloaded files for ${selectedIds.size} selected ${if (selectedIds.size == 1) "title" else "titles"}? This cannot be undone.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val ids = selectedIds.toList()
                        val media = anime
                        confirmDelete = false
                        scope.launch {
                            val selection = withContext(Dispatchers.IO) {
                                viewModel.downloadedSelection(media, ids)
                            }
                            withContext(Dispatchers.IO) {
                                viewModel.deleteSelection(media, selection.mapValues { (_, itemIds) -> itemIds.toSet() })
                            }
                            selectedIds = emptySet()
                        }
                    },
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun DownloadedTitleCatalog(
    catalog: DownloadCatalog,
    anime: Boolean,
    query: String,
    sort: DownloadSort,
    inLibrary: Boolean?,
    onLibraryFilter: (Boolean?) -> Unit,
    sourceId: Long?,
    onSourceFilter: (Long?) -> Unit,
    selectedIds: Set<Long>,
    onToggleSelection: (Long) -> Unit,
    onOpenTitle: (Long) -> Unit,
) {
    val collator = remember { Collator.getInstance() }
    var sourceExpanded by remember { mutableStateOf(false) }
    val sources = remember(catalog.titles, collator) { sourcesOf(catalog.titles, collator) }
    val titles = remember(catalog.titles, query, sort, inLibrary, sourceId) {
        filterAndSortTitles(
            titles = catalog.titles,
            inLibrary = inLibrary,
            sourceId = sourceId,
            sort = sort,
            query = query,
            collator = collator,
        )
    }
    val occupied = remember(catalog.titles) { occupiedBytes(catalog.titles) }
    var showStorageDetails by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = inLibrary == null,
                onClick = { onLibraryFilter(null) },
                label = { Text("All downloads") },
            )
            FilterChip(
                selected = inLibrary == true,
                onClick = { onLibraryFilter(if (inLibrary == true) null else true) },
                label = { Text("In library") },
            )
            FilterChip(
                selected = inLibrary == false,
                onClick = { onLibraryFilter(if (inLibrary == false) null else false) },
                label = { Text("Not in library") },
            )
            Box {
                FilterChip(
                    selected = sourceId != null,
                    onClick = { sourceExpanded = true },
                    label = { Text(sources.firstOrNull { it.sourceId == sourceId }?.sourceName ?: "Source") },
                )
                DropdownMenu(expanded = sourceExpanded, onDismissRequest = { sourceExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text("All sources") },
                        onClick = { onSourceFilter(null); sourceExpanded = false },
                    )
                    sources.forEach { source ->
                        DropdownMenuItem(
                            text = { Text(source.sourceName) },
                            onClick = { onSourceFilter(source.sourceId); sourceExpanded = false },
                        )
                    }
                }
            }
        }
        if (query.isBlank() && catalog.titles.isNotEmpty()) {
            DownloadedTitlesFeaturedCarousel(
                titles = catalog.titles.sortedByDescending { it.count }.take(5),
                anime = anime,
                onOpenTitle = onOpenTitle,
            )
        }
        Card(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                .clickable { showStorageDetails = true },
        ) {
            Column(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("Downloaded storage", style = MaterialTheme.typography.titleSmall)
                Text(
                    if (catalog.measuring) "Measuring downloaded files…" else formatDownloadBytes(occupied),
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    "${catalog.titles.size} titles · ${catalog.titles.sumOf { it.count }} ${if (anime) "episodes" else "chapters"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                catalog.volume?.let { volume ->
                    Text(
                        "Free on ${volume.path}: ${formatDownloadBytes(volume.availableBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        if (titles.isEmpty()) {
            Box(
                Modifier.fillMaxWidth().weight(1f).padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    if (catalog.titles.isEmpty()) "No downloaded titles yet" else "No matching titles",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 148.dp),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(titles, key = { it.id }) { title ->
                    DownloadedTitleCard(
                        title = title,
                        anime = anime,
                        selected = title.id in selectedIds,
                        selecting = selectedIds.isNotEmpty(),
                        onClick = { if (selectedIds.isNotEmpty()) onToggleSelection(title.id) else onOpenTitle(title.id) },
                        onLongClick = { if (selectedIds.isEmpty()) onToggleSelection(title.id) },
                    )
                }
            }
        }
    }
    if (showStorageDetails) {
        ModalBottomSheet(
            onDismissRequest = { showStorageDetails = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            val usage = remember(catalog.volume, occupied) { storageUsage(catalog.volume, occupied) }
            val largest = remember(catalog.titles) { largestDownloads(catalog.titles) }
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Storage details", style = MaterialTheme.typography.titleLarge)
                Text(catalog.volume?.path ?: "Downloads storage location unavailable", style = MaterialTheme.typography.bodySmall)
                Text("Downloads: " + formatDownloadBytes(usage?.downloads ?: occupied))
                Text("Other used: " + (usage?.let { formatDownloadBytes(it.otherUsed) } ?: "Unknown"))
                Text("Free space: " + (usage?.let { formatDownloadBytes(it.free) } ?: catalog.volume?.availableBytes?.let(::formatDownloadBytes) ?: "Unknown"))
                Text("Largest downloads", style = MaterialTheme.typography.titleMedium)
                if (largest.isEmpty()) {
                    Text("No measured downloads", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    largest.forEach { title ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(title.title, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(formatDownloadBytes(title.bytes))
                        }
                    }
                }
                TextButton(onClick = { showStorageDetails = false }) { Text("Close") }
            }
        }
    }
}

@Composable
private fun DownloadedTitlesFeaturedCarousel(
    titles: List<DownloadedTitle>,
    anime: Boolean,
    onOpenTitle: (Long) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "Featured downloads",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(titles, key = { "featured-${it.id}" }) { title ->
                Card(Modifier.size(width = 124.dp, height = 190.dp).clickable { onOpenTitle(title.id) }) {
                    Column {
                        AsyncImage(
                            model = title.cover,
                            contentDescription = title.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().weight(1f),
                        )
                        Column(
                            Modifier.fillMaxWidth().padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(title.title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(title.count.toString() + if (anime) " episodes" else " chapters", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
@Composable
private fun DownloadedTitleCard(
    title: DownloadedTitle,
    anime: Boolean,
    selected: Boolean,
    selecting: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Card(
        Modifier.fillMaxWidth().combinedClickable(
            onClick = onClick,
            onLongClick = onLongClick,
        ),
    ) {
        Column {
            AsyncImage(
                model = title.cover,
                contentDescription = title.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().aspectRatio(0.68f),
            )
            Column(
                Modifier.fillMaxWidth().padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    title.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${title.count} ${if (anime) "episodes" else "chapters"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    title.sourceName,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                title.bytes?.let {
                    Text(formatDownloadBytes(it), style = MaterialTheme.typography.labelSmall)
                }
                if (selecting || selected) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = selected, onCheckedChange = { onClick() })
                        Text(if (selected) "Selected" else "Select", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

private val DownloadSort.label: String
    get() = when (this) {
        DownloadSort.Title -> "Title"
        DownloadSort.Recent -> "Recently downloaded"
        DownloadSort.Size -> "Largest first"
        DownloadSort.Count -> "Most items"
    }

private fun formatDownloadBytes(bytes: Long?): String {
    if (bytes == null) return "Unknown size"
    if (bytes < 1024L) return "$bytes B"
    val units = listOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var unit = -1
    do {
        value /= 1024.0
        unit++
    } while (value >= 1024.0 && unit < units.lastIndex)
    return String.format("%.1f %s", value, units[unit])
}
