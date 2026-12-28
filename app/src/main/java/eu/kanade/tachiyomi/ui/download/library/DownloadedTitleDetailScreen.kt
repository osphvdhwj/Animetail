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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import eu.kanade.presentation.util.Screen as VoyagerScreen
import eu.kanade.tachiyomi.ui.download.library.data.ExternalDownloadEntry
import eu.kanade.tachiyomi.ui.download.library.data.externalDownloadMimeType
import eu.kanade.tachiyomi.ui.download.library.data.externalDownloadPlaylist
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedItem
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedTitleDetails
import eu.kanade.tachiyomi.ui.download.library.model.DownloadsState
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.reader.ReaderActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mihon.app.di.appGraph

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
    val details = (state as? DownloadsState.Ready)?.data
    val visibleIds = remember(details?.items) { details?.items.orEmpty().mapTo(linkedSetOf()) { it.id } }
    val selected = selectedIds intersect visibleIds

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

    fun playSelectionExternally(items: List<DownloadedItem>, startId: Long) {
        val start = items.indexOfFirst { it.id == startId }
        if (start < 0) return
        val queue = items.drop(start)
        scope.launch {
            val entries = withContext(Dispatchers.IO) {
                queue.map { item ->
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

    fun openItem(item: DownloadedItem, external: Boolean? = null) {
        scope.launch {
            if (!withContext(Dispatchers.IO) { viewModel.isOnDisk(anime, titleId, item.id) }) {
                viewModel.refresh(anime)
                return@launch
            }
            if (anime) {
                val useExternal = external ?: context.appGraph.playerPreferences.alwaysUseExternalPlayer().get()
                if (useExternal) {
                    playSelectionExternally(details?.items.orEmpty(), item.id)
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
            TopAppBar(
                title = {
                    Text(if (selected.isEmpty()) {
                        if (anime) "Downloaded episodes" else "Downloaded chapters"
                    } else {
                        "${selected.size} selected"
                    })
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (selected.isNotEmpty()) selectedIds = emptySet() else navigator.pop()
                    }) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = if (selected.isEmpty()) "Back" else "Clear selection")
                    }
                },
                actions = {
                    if (selected.isNotEmpty()) {
                        if (anime) {
                            IconButton(onClick = { details?.items?.let { playSelectionExternally(it.filter { item -> item.id in selected }, it.firstOrNull { item -> item.id in selected }?.id ?: return@IconButton) } }) {
                                Icon(Icons.Outlined.PlayArrow, contentDescription = "Play selected externally")
                            }
                        }
                        IconButton(onClick = { updateFinished(true) }) {
                            Icon(Icons.Outlined.Check, contentDescription = "Mark completed")
                        }
                        IconButton(onClick = { updateBookmarks(true) }) {
                            Icon(Icons.Outlined.Bookmark, contentDescription = "Bookmark selected")
                        }
                        IconButton(onClick = { pendingDelete = selected }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Delete selected")
                        }
                        TextButton(onClick = { selectedIds = emptySet() }) { Text("Cancel") }
                    }
                },
            )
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
                        onPlayFromHere = { item -> playSelectionExternally(result.data.items, item.id) },
                        onToggleFinished = { item ->
                            scope.launch { withContext(Dispatchers.IO) { viewModel.updateFinished(anime, titleId, item) } }
                        },
                        onToggleBookmark = { item ->
                            scope.launch { withContext(Dispatchers.IO) { viewModel.updateBookmark(anime, titleId, item) } }
                        },
                        onDelete = { item -> pendingDelete = setOf(item.id) },
                        modifier = Modifier.padding(padding),
                    )
                }
            }
        }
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
    onPlayFromHere: (DownloadedItem) -> Unit,
    onToggleFinished: (DownloadedItem) -> Unit,
    onToggleBookmark: (DownloadedItem) -> Unit,
    onDelete: (DownloadedItem) -> Unit,
    modifier: Modifier = Modifier,
) {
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
            Text(
                if (anime) "Episodes" else "Chapters",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
            )
        }
        if (details.items.isEmpty()) {
            item(key = "empty-items") {
                Text(
                    if (anime) "No downloaded episodes" else "No downloaded chapters",
                    modifier = Modifier.padding(vertical = 24.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(details.items, key = { it.id }) { item ->
                DownloadedTitleItemRow(
                    item = item,
                    anime = anime,
                    selected = item.id in selected,
                    selecting = selected.isNotEmpty(),
                    onSelect = { onToggleSelection(item.id) },
                    onOpen = { external -> onOpen(item, external) },
                    onPlayFromHere = { onPlayFromHere(item) },
                    onToggleFinished = { onToggleFinished(item) },
                    onToggleBookmark = { onToggleBookmark(item) },
                    onDelete = { onDelete(item) },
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
    onPlayFromHere: () -> Unit,
    onToggleFinished: () -> Unit,
    onToggleBookmark: () -> Unit,
    onDelete: () -> Unit,
) {
    val context = LocalContext.current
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
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = "More actions")
                }
                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                    val close = { menuExpanded = false }
                    if (anime) {
                        DropdownMenuItem(text = { Text("Play internally") }, onClick = { close(); onOpen(false) })
                        DropdownMenuItem(text = { Text("Play externally") }, onClick = { close(); onOpen(true) })
                        DropdownMenuItem(text = { Text("Play from here externally") }, onClick = { close(); onPlayFromHere() })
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
