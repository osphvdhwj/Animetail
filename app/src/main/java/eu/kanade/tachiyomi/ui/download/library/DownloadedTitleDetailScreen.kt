package eu.kanade.tachiyomi.ui.download.library

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import tachiyomi.presentation.core.components.AppIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import coil3.compose.AsyncImage
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.components.FloatingTopBarPill
import eu.kanade.presentation.util.Screen as VoyagerScreen
import eu.kanade.tachiyomi.ui.download.library.data.ExternalDownloadEntry
import eu.kanade.tachiyomi.ui.download.library.data.externalDownloadMimeType
import eu.kanade.tachiyomi.ui.download.library.data.externalDownloadPlaylist
import eu.kanade.tachiyomi.ui.download.library.domain.DownloadedItemFilter
import eu.kanade.tachiyomi.ui.download.library.domain.DownloadedItemOrder
import eu.kanade.tachiyomi.ui.download.library.domain.filterAndSort
import eu.kanade.tachiyomi.ui.download.library.domain.nextItem
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedItem
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedTitleDetails
import eu.kanade.tachiyomi.ui.download.library.model.DownloadsState
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.player.PlayerActivity
import eu.kanade.tachiyomi.ui.reader.ReaderActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mihon.app.di.appGraph
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.design.AppearanceSurfaceCategory
import tachiyomi.presentation.core.design.LocalAppearanceSurfaceCategory

/** Voyager destination for the downloaded episodes or chapters of one title. */
data class DownloadedTitleDetailScreen(
    val anime: Boolean,
    val titleId: Long,
) : VoyagerScreen() {
    @Composable
    override fun Content() {
        DownloadedTitleDetailContent(anime, titleId)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DownloadedTitleDetailContent(anime: Boolean, titleId: Long) {
    val viewModel = metroViewModel<DownloadedTitlesViewModel>()
    val navigator = LocalNavigator.currentOrThrow
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by viewModel.details(anime, titleId).collectAsStateWithLifecycle()
    var selectedIds by rememberSaveable(anime, titleId) { mutableStateOf(emptySet<Long>()) }
    var pendingDelete by remember { mutableStateOf<Set<Long>?>(null) }
    var detailsItem by remember { mutableStateOf<DownloadedItem?>(null) }
    var titleMenuExpanded by remember { mutableStateOf(false) }
    val details = (state as? DownloadsState.Ready)?.data
    val visibleIds = remember(details?.items) { details?.items.orEmpty().mapTo(linkedSetOf()) { it.id } }
    val selected = selectedIds intersect visibleIds
    LaunchedEffect(visibleIds) {
        selectedIds = selectedIds.intersect(visibleIds)
    }

    fun delete(ids: Set<Long>) {
        scope.launch {
            withContext(Dispatchers.IO) {
                viewModel.deleteSelection(anime, mapOf(titleId to ids))
            }
            selectedIds = emptySet()
            pendingDelete = null
        }
    }

    fun updateFinished(finished: Boolean) {
        scope.launch {
            withContext(Dispatchers.IO) {
                viewModel.setFinished(anime, mapOf(titleId to selected.toList()), finished)
            }
            selectedIds = emptySet()
        }
    }

    fun updateBookmarks(bookmarked: Boolean) {
        scope.launch {
            withContext(Dispatchers.IO) {
                viewModel.setBookmarks(anime, titleId, selected, bookmarked)
            }
            selectedIds = emptySet()
        }
    }

    fun playItemsExternally(items: List<DownloadedItem>) {
        if (items.isEmpty()) return
        scope.launch {
            val entries = withContext(Dispatchers.IO) {
                items.map { item ->
                    val file = item.file ?: return@map null
                    val uri = file.videoUri ?: return@map null
                    ExternalDownloadEntry(
                        uri = uri,
                        title = item.name,
                        durationSeconds = item.durationMs?.takeIf { it > 0 }?.div(1000L),
                        mimeType = externalDownloadMimeType(file.fileName),
                        sizeBytes = file.bytes,
                    )
                }
            }
            if (entries.any { it == null } || entries.isEmpty()) {
                viewModel.refresh(true)
                return@launch
            }
            val intent = withContext(Dispatchers.IO) {
                externalDownloadPlaylist(context, details?.title?.title.orEmpty(), entries.filterNotNull())
            }
            context.startActivity(intent)
        }
    }

    fun playItemsInternally(items: List<DownloadedItem>) {
        if (!anime || items.isEmpty()) return
        scope.launch {
            val uris = withContext(Dispatchers.IO) {
                items.map { item ->
                    if (!viewModel.isOnDisk(true, titleId, item.id)) return@map null
                    item.file?.videoUri
                }
            }
            if (uris.any { it == null } || uris.isEmpty()) {
                viewModel.refresh(true)
                return@launch
            }
            val playableUris = uris.filterNotNull()
            context.startActivity(
                PlayerActivity.newFileIntent(
                    context = context,
                    videoUri = playableUris.first(),
                    title = details?.title?.title,
                    queue = playableUris,
                ),
            )
        }
    }

    fun openItem(item: DownloadedItem, external: Boolean? = null) {
        scope.launch {
            if (!withContext(Dispatchers.IO) { viewModel.isOnDisk(anime, titleId, item.id) }) {
                viewModel.refresh(anime)
                return@launch
            }
            if (anime) {
                val useExternal = external ?: context.appGraph.playerPreferences.alwaysUseExternalPlayer().get()
                if (useExternal) {
                    playItemsExternally(listOf(item))
                } else {
                    MainActivity.startPlayerActivity(context, titleId, item.id, false)
                }
            } else {
                context.startActivity(ReaderActivity.newIntent(context, titleId, item.id))
            }
        }
    }

    Scaffold(
        topBar = {
            CompositionLocalProvider(
                LocalAppearanceSurfaceCategory provides AppearanceSurfaceCategory.TOP_BAR,
            ) {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                title = {
                    FloatingTopBarPill {
                        Text(if (selected.isEmpty()) {
                            if (anime) "Downloaded episodes" else "Downloaded chapters"
                        } else {
                            "${selected.size} selected"
                        })
                    }
                },
                navigationIcon = {
                    AppIconButton(onClick = {
                        if (selected.isNotEmpty()) selectedIds = emptySet() else navigator.pop()
                    }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = if (selected.isEmpty()) "Back" else "Clear selection")
                    }
                },
                actions = {
                    if (selected.isNotEmpty()) {
                        if (anime) {
                            AppIconButton(onClick = { details?.items?.filter { it.id in selected }?.let(::playItemsExternally) }) {
                                Icon(Icons.Outlined.PlayArrow, contentDescription = "Play selected externally")
                            }
                            TextButton(onClick = { details?.items?.filter { it.id in selected }?.let(::playItemsInternally) }) {
                                Text("Play internally")
                            }
                        }
                        AppIconButton(onClick = { updateFinished(true) }) {
                            Icon(Icons.Outlined.Check, contentDescription = "Mark completed")
                        }
                        TextButton(onClick = { updateFinished(false) }) { Text("Mark unfinished") }
                        AppIconButton(onClick = { updateBookmarks(true) }) {
                            Icon(Icons.Outlined.Bookmark, contentDescription = "Bookmark selected")
                        }
                        AppIconButton(onClick = { pendingDelete = selected }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete selected")
                        }
                        TextButton(onClick = { selectedIds = emptySet() }) { Text("Cancel") }
                    } else if (!details?.items.isNullOrEmpty()) {
                        details?.items?.let { items ->
                            nextItem(items)?.let { next ->
                                AppIconButton(onClick = { openItem(next) }) {
                                    Icon(Icons.Outlined.PlayArrow, contentDescription = if (next.started && !next.finished) "Resume" else "Play next")
                                }
                            }
                            Box {
                                AppIconButton(onClick = { titleMenuExpanded = true }) {
                                    Icon(Icons.Rounded.MoreVert, contentDescription = "Title actions")
                                }
                                DropdownMenu(expanded = titleMenuExpanded, onDismissRequest = { titleMenuExpanded = false }) {
                                    if (anime) {
                                        DropdownMenuItem(text = { Text("Play all internally") }, onClick = {
                                            titleMenuExpanded = false
                                            playItemsInternally(items)
                                        })
                                    }
                                    DropdownMenuItem(text = { Text("Mark all unfinished") }, onClick = {
                                        titleMenuExpanded = false
                                        scope.launch {
                                            withContext(Dispatchers.IO) {
                                                viewModel.setFinished(anime, mapOf(titleId to items.map { it.id }), false)
                                            }
                                        }
                                    })
                                    DropdownMenuItem(text = { Text("Delete finished") }, onClick = { titleMenuExpanded = false; pendingDelete = items.filter { it.finished }.mapTo(linkedSetOf()) { it.id }.takeIf { it.isNotEmpty() } })
                                    DropdownMenuItem(text = { Text("Delete all downloads") }, onClick = { titleMenuExpanded = false; pendingDelete = items.mapTo(linkedSetOf()) { it.id } })
                                }
                            }
                        }
                    }
                },
            )
            }
        },
    ) { padding ->
        when (val result = state) {
            DownloadsState.Loading -> Box(
                Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }

            DownloadsState.Failed -> Column(
                Modifier.fillMaxSize().padding(padding).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text("Couldn't load downloaded items.")
                TextButton(onClick = viewModel::retry) { Text("Retry") }
            }

            is DownloadsState.Ready -> {
                if (result.data == null) {
                    Box(
                        Modifier.fillMaxSize().padding(padding).padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("This downloaded title is no longer available.")
                    }
                } else {
                    DownloadedTitleDetailList(
                        details = result.data,
                        anime = anime,
                        selected = selected,
                        onToggleSelection = { id ->
                            selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
                        },
                        onOpen = ::openItem,
                        onToggleFinished = { item ->
                            scope.launch { withContext(Dispatchers.IO) { viewModel.updateFinished(anime, titleId, item) } }
                        },
                        onToggleBookmark = { item ->
                            scope.launch { withContext(Dispatchers.IO) { viewModel.updateBookmark(anime, titleId, item) } }
                        },
                        onDelete = { item -> pendingDelete = setOf(item.id) },
                        onShowDetails = { item -> detailsItem = item },
                        modifier = Modifier.padding(padding),
                    )
                }
            }
        }
    }

    detailsItem?.let { item ->
        DownloadedItemDetailsSheet(item, anime, details?.title, viewModel) { detailsItem = null }
    }

    pendingDelete?.let { ids ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(if (ids.size == 1) "Delete downloaded item?" else "Delete downloaded items?") },
            text = {
                Text("Permanently delete the selected downloaded files? This cannot be undone.")
            },
            confirmButton = {
                TextButton(onClick = { delete(ids) }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun DownloadedTitleDetailList(
    details: DownloadedTitleDetails,
    anime: Boolean,
    selected: Set<Long>,
    onToggleSelection: (Long) -> Unit,
    onOpen: (DownloadedItem, Boolean?) -> Unit,
    onToggleFinished: (DownloadedItem) -> Unit,
    onToggleBookmark: (DownloadedItem) -> Unit,
    onDelete: (DownloadedItem) -> Unit,
    onShowDetails: (DownloadedItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    var filter by rememberSaveable(details.title.id) { mutableStateOf(DownloadedItemFilter.All) }
    var order by rememberSaveable(details.title.id) { mutableStateOf(DownloadedItemOrder.Source) }
    var filterExpanded by remember { mutableStateOf(false) }
    var orderExpanded by remember { mutableStateOf(false) }
    val visibleItems = remember(details.items, filter, order) { filterAndSort(details.items, filter, order) }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "title-header") {
            Row(
                Modifier.fillMaxWidth().padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AsyncImage(
                    model = details.title.cover,
                    contentDescription = details.title.title,
                    modifier = Modifier.size(width = 88.dp, height = 124.dp),
                    contentScale = ContentScale.Crop,
                )
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(details.title.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Text(details.title.sourceName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${details.items.size} ${if (anime) "episodes" else "chapters"} downloaded", style = MaterialTheme.typography.labelLarge)
                    details.title.bytes?.let { Text(formatDownloadBytes(it), style = MaterialTheme.typography.bodySmall) }
                }
            }
            if (details.description.isNullOrBlank().not() || details.genres.isNotEmpty()) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    details.description?.takeIf(String::isNotBlank)?.let {
                        Text(it, style = MaterialTheme.typography.bodyMedium, maxLines = 5, overflow = TextOverflow.Ellipsis)
                    }
                    if (details.genres.isNotEmpty()) {
                        Text(details.genres.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Text(if (anime) "Episodes" else "Chapters", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp, bottom = 2.dp))
        }
        if (details.items.isNotEmpty()) {
            item(key = "item-filters") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box {
                        TextButton(onClick = { filterExpanded = true }) { Icon(Icons.Rounded.FilterList, contentDescription = null); Text(filter.name) }
                        DropdownMenu(expanded = filterExpanded, onDismissRequest = { filterExpanded = false }) {
                            DownloadedItemFilter.entries.forEach { option -> DropdownMenuItem(text = { Text(option.name) }, onClick = { filter = option; filterExpanded = false }) }
                        }
                    }
                    Box {
                        TextButton(onClick = { orderExpanded = true }) { Icon(Icons.AutoMirrored.Outlined.Sort, contentDescription = null); Text(order.name) }
                        DropdownMenu(expanded = orderExpanded, onDismissRequest = { orderExpanded = false }) {
                            DownloadedItemOrder.entries.forEach { option -> DropdownMenuItem(text = { Text(option.name) }, onClick = { order = option; orderExpanded = false }) }
                        }
                    }
                    Text(visibleItems.size.toString() + "/" + details.items.size, modifier = Modifier.align(Alignment.CenterVertically), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        if (visibleItems.isEmpty()) {
            item(key = "empty-items") {
                Text(
                    if (details.items.isEmpty()) "No downloaded items" else "No items match this filter",
                    modifier = Modifier.padding(vertical = 24.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(visibleItems, key = { it.id }) { item ->
                DownloadedTitleItemRow(
                    item = item,
                    anime = anime,
                    selected = item.id in selected,
                    selecting = selected.isNotEmpty(),
                    onSelect = { onToggleSelection(item.id) },
                    onOpen = { external -> onOpen(item, external) },
                    onToggleFinished = { onToggleFinished(item) },
                    onToggleBookmark = { onToggleBookmark(item) },
                    onDelete = { onDelete(item) },
                    onShowDetails = { onShowDetails(item) },
                )
            }
        }
    }
}

@Composable
private fun DownloadedTitleItemRow(
    item: DownloadedItem,
    anime: Boolean,
    selected: Boolean,
    selecting: Boolean,
    onSelect: () -> Unit,
    onOpen: (Boolean?) -> Unit,
    onToggleFinished: () -> Unit,
    onToggleBookmark: () -> Unit,
    onDelete: () -> Unit,
    onShowDetails: () -> Unit,
) {
    val viewModel = metroViewModel<DownloadedTitlesViewModel>()
    val file = item.file
    val cachedThumbnail = remember(file) { file?.let(viewModel::cachedThumbnail) }
    val thumbnail by produceState(cachedThumbnail ?: file?.firstPageUri ?: file?.videoUri, file) {
        if (cachedThumbnail == null && file != null) {
            value = viewModel.downloadedThumbnail(file)?.let(android.net.Uri::parse)
                ?: file.firstPageUri
                ?: file.videoUri
        }
    }
    val duration by produceState(item.durationMs, item.durationMs, file) {
        value = item.durationMs ?: if (anime && file != null) viewModel.videoDuration(file) else null
    }
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        Modifier.fillMaxWidth()
            .combinedClickable(
                onClick = { if (selecting) onSelect() else onOpen(null) },
                onLongClick = onSelect,
            )
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selecting) {
            Checkbox(checked = selected, onCheckedChange = { onSelect() })
        }
        AsyncImage(
            model = thumbnail ?: file?.videoUri ?: file?.firstPageUri,
            contentDescription = null,
            modifier = Modifier.size(width = 88.dp, height = 66.dp),
            contentScale = ContentScale.Crop,
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(item.name, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                when {
                    item.finished -> "Completed"
                    item.started -> "In progress"
                    else -> "Not started"
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (item.finished) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val metadata = buildList {
                file?.let { add(formatDownloadBytes(it.bytes)) }
                duration?.takeIf { it > 0 }?.let { add(formatDownloadDuration(it)) }
                file?.pageCount?.takeIf { it > 0 }?.let { add("$it pages") }
                item.scanlator?.takeIf(String::isNotBlank)?.let(::add)
            }
            if (metadata.isNotEmpty()) {
                Text(metadata.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (item.bookmarked) {
                Text("Bookmarked", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }
        if (!selecting) {
            Box {
                AppIconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "More actions")
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    val close = { menuExpanded = false }
                    DropdownMenuItem(text = { Text("Details") }, onClick = { close(); onShowDetails() })
                    if (anime) {
                        DropdownMenuItem(text = { Text("Play internally") }, onClick = { close(); onOpen(false) })
                        DropdownMenuItem(text = { Text("Play externally") }, onClick = { close(); onOpen(true) })
                    } else {
                        DropdownMenuItem(text = { Text("Open chapter") }, onClick = { close(); onOpen(null) })
                    }
                    DropdownMenuItem(
                        text = { Text(if (item.finished) "Mark unfinished" else "Mark completed") },
                        leadingIcon = { Icon(Icons.Outlined.Check, null) },
                        onClick = { close(); onToggleFinished() },
                    )
                    DropdownMenuItem(
                        text = { Text(if (item.bookmarked) "Remove bookmark" else "Bookmark") },
                        leadingIcon = { Icon(Icons.Outlined.Bookmark, null) },
                        onClick = { close(); onToggleBookmark() },
                    )
                    DropdownMenuItem(
                        text = { Text("Delete") },
                        leadingIcon = { Icon(Icons.Outlined.Delete, null) },
                        onClick = { close(); onDelete() },
                    )
                }
            }
        }
    }
}

private fun formatDownloadBytes(bytes: Long): String {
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

private fun formatDownloadDuration(milliseconds: Long): String {
    val seconds = (milliseconds / 1000).coerceAtLeast(0)
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val remainder = seconds % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, remainder) else "%d:%02d".format(minutes, remainder)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DownloadedItemDetailsSheet(item: DownloadedItem, anime: Boolean, title: eu.kanade.tachiyomi.ui.download.library.model.DownloadedTitle?, viewModel: DownloadedTitlesViewModel, onDismiss: () -> Unit) {
    val file = item.file
    val metadata by produceState<eu.kanade.tachiyomi.ui.download.library.data.DownloadedVideoMetadata?>(null, file) {
        value = if (anime && file != null) viewModel.videoMetadata(file) else null
    }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(item.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            title?.let { Text(it.title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            Text(listOfNotNull(if (item.finished) "Completed" else if (item.started) "In progress" else "Not started", if (item.bookmarked) "Bookmarked" else null, file?.let { formatDownloadBytes(it.bytes) }, item.durationMs?.takeIf { it > 0 }?.let(::formatDownloadDuration)).joinToString(" · "), style = MaterialTheme.typography.labelLarge)
            Text("File", style = MaterialTheme.typography.titleMedium)
            DetailMetadataRow("Name", file?.fileName ?: item.name)
            file?.let {
                DetailMetadataRow("Size", formatDownloadBytes(it.bytes))
                DetailMetadataRow("Path", it.filePath)
                DetailMetadataRow("Format", it.fileName.substringAfterLast('.', "").uppercase().ifBlank { "Unknown" })
                DetailMetadataRow("Modified", if (it.modifiedAt > 0) java.text.DateFormat.getDateTimeInstance().format(java.util.Date(it.modifiedAt)) else "Unknown")
                it.pageCount?.let { count -> DetailMetadataRow("Pages", count.toString()) }
            }
            if (anime) metadata?.let { info ->
                Text("Video metadata", style = MaterialTheme.typography.titleMedium)
                if (info.width != null && info.height != null) DetailMetadataRow("Resolution", info.width.toString() + " × " + info.height)
                info.videoMime?.let { DetailMetadataRow("Video codec", it) }
                info.videoBitrate?.let { DetailMetadataRow("Video bitrate", it.toString() + " bps") }
                info.frameRate?.let { DetailMetadataRow("Frame rate", it.toString() + " fps") }
                info.audioMime?.let { DetailMetadataRow("Audio codec", it) }
                info.audioBitrate?.let { DetailMetadataRow("Audio bitrate", it.toString() + " bps") }
                info.audioSampleRate?.let { DetailMetadataRow("Audio sample rate", it.toString() + " Hz") }
                info.audioChannels?.let { DetailMetadataRow("Audio channels", it.toString()) }
            }
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    }
}

@Composable
private fun DetailMetadataRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, modifier = Modifier.width(104.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
    }
}