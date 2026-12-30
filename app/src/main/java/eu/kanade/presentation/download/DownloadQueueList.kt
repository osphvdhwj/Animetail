package eu.kanade.presentation.download

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.presentation.components.DropdownMenu
import eu.kanade.presentation.design.DS
import eu.kanade.tachiyomi.data.download.manga.model.MangaDownload
import eu.kanade.tachiyomi.ui.download.DownloadQueueEntry
import eu.kanade.tachiyomi.ui.download.DownloadQueueSection
import sh.calvin.reorderable.ReorderableCollectionItemScope
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.ListGroupHeader
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun DownloadQueueList(
    sections: List<DownloadQueueSection>,
    lazyListState: LazyListState,
    contentPadding: PaddingValues,
    onReorder: (List<DownloadQueueEntry>) -> Unit,
    onMove: (DownloadQueueEntry, toTop: Boolean) -> Unit,
    onMoveSeries: (DownloadQueueEntry, toTop: Boolean) -> Unit,
    onCancel: (DownloadQueueEntry) -> Unit,
    onCancelSeries: (DownloadQueueEntry) -> Unit,
    selectedIds: Set<Long>,
    onToggleSelection: (DownloadQueueEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val sectionsState = remember { sections.toMutableStateList() }
    val reorderableState = rememberReorderableLazyListState(lazyListState) { from, to ->
        val fromKey = from.key as String
        val toKey = to.key as String
        when {
            fromKey.startsWith(SECTION_KEY) && toKey.startsWith(SECTION_KEY) -> {
                val fromIndex = sectionsState.indexOfFirst { it.key == fromKey }
                val toIndex = sectionsState.indexOfFirst { it.key == toKey }
                if (fromIndex != -1 && toIndex != -1) {
                    sectionsState.add(toIndex, sectionsState.removeAt(fromIndex))
                }
            }

            // Downloads do not change section.
            fromKey.startsWith(DOWNLOAD_KEY) && toKey.startsWith(DOWNLOAD_KEY) -> {
                val sectionIndex = sectionsState.indexOfFirst { section ->
                    section.downloads.any { it.key == fromKey }
                }
                if (sectionIndex != -1) {
                    val section = sectionsState[sectionIndex]
                    val toIndex = section.downloads.indexOfFirst { it.key == toKey }
                    if (toIndex != -1) {
                        val downloads = section.downloads.toMutableList()
                        val fromIndex = downloads.indexOfFirst { it.key == fromKey }
                        downloads.add(toIndex, downloads.removeAt(fromIndex))
                        sectionsState[sectionIndex] = section.copy(downloads = downloads)
                    }
                }
            }
        }
    }

    LaunchedEffect(sections, reorderableState.isAnyItemDragging) {
        if (!reorderableState.isAnyItemDragging) {
            sectionsState.clear()
            sectionsState.addAll(sections)
        }
    }

    val onDragStopped = { onReorder(sectionsState.flatMap { it.downloads }) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        state = lazyListState,
        contentPadding = contentPadding,
    ) {
        sectionsState.forEach { section ->
            item(key = section.key) {
                ReorderableItem(reorderableState, section.key) {
                    DownloadQueueHeader(section = section, onDragStopped = onDragStopped)
                }
            }
            items(
                items = section.downloads,
                key = { it.key },
            ) { download ->
                ReorderableItem(reorderableState, download.key) {
                    DownloadQueueItemRow(
                        download = download,
                        onDragStopped = onDragStopped,
                        onMove = { toTop -> onMove(download, toTop) },
                        onMoveSeries = { toTop -> onMoveSeries(download, toTop) },
                        onCancel = { onCancel(download) },
                        onCancelSeries = { onCancelSeries(download) },
                        isSelected = download.id in selectedIds,
                        selectionMode = selectedIds.isNotEmpty(),
                        onToggleSelection = { onToggleSelection(download) },
                    )
                }
            }
        }
    }
}

// Lazy list keys must fit in a Bundle.
private const val SECTION_KEY = "section-"
private const val DOWNLOAD_KEY = "download-"

private val DownloadQueueSection.key: String get() = "$SECTION_KEY$id"

private val DownloadQueueEntry.key: String
    get() = when (this) {
        is DownloadQueueEntry.Manga -> "${DOWNLOAD_KEY}manga-${download.chapter.id}"
        is DownloadQueueEntry.Anime -> "${DOWNLOAD_KEY}anime-${download.episode.id}"
    }

@Composable
private fun ReorderableCollectionItemScope.DownloadQueueHeader(
    section: DownloadQueueSection,
    onDragStopped: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
    ) {
        Row(
            modifier = Modifier.padding(end = DS.Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ListGroupHeader(
                text = "${section.name} (${section.downloads.size})",
                modifier = Modifier.weight(1f),
            )
            DragHandle(onDragStopped = onDragStopped)
        }
    }
}

@Composable
private fun ReorderableCollectionItemScope.DownloadQueueItemRow(
    download: DownloadQueueEntry,
    onDragStopped: () -> Unit,
    onMove: (toTop: Boolean) -> Unit,
    onMoveSeries: (toTop: Boolean) -> Unit,
    onCancel: () -> Unit,
    onCancelSeries: () -> Unit,
    isSelected: Boolean,
    selectionMode: Boolean,
    onToggleSelection: () -> Unit,
) {
    Surface(
        color = if (isSelected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.background
        },
    ) {
        Row(
            modifier = Modifier
                .combinedClickable(
                    onClick = { if (selectionMode) onToggleSelection() },
                    onLongClick = onToggleSelection,
                )
                .padding(
                    start = DS.Spacing.sm,
                    end = DS.Spacing.xs,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DragHandle(onDragStopped = onDragStopped)
            val bodyModifier = Modifier
                .weight(1f)
                .padding(vertical = DS.Spacing.sm)
            when (download) {
                is DownloadQueueEntry.Anime -> AnimeDownloadItemBody(
                    download = download.download,
                    modifier = bodyModifier,
                )

                is DownloadQueueEntry.Manga -> MangaDownloadItemBody(
                    download = download.download,
                    modifier = bodyModifier,
                )
            }
            DownloadQueueItemMenu(
                onMove = onMove,
                onMoveSeries = onMoveSeries,
                onCancel = onCancel,
                onCancelSeries = onCancelSeries,
            )
        }
    }
}

@Composable
private fun MangaDownloadItemBody(
    download: MangaDownload,
    modifier: Modifier = Modifier,
) {
    val status by download.statusFlow.collectAsState()
    val progress by download.progressFlow.collectAsState(initial = 0)
    val animatedProgress by animateFloatAsState(progress / 100f, label = "progress")
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(DS.Spacing.xs),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(DS.Spacing.sm)) {
            Text(
                text = download.manga.title,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
            )
            if (status == MangaDownload.State.DOWNLOADING) {
                Text(
                    text = "$progress%",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        Text(
            text = download.chapter.name,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodySmall,
        )
        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = DS.Spacing.xs),
        )
    }
}

@Composable
private fun ReorderableCollectionItemScope.DragHandle(onDragStopped: () -> Unit) {
    Icon(
        imageVector = Icons.Outlined.DragHandle,
        contentDescription = null,
        modifier = Modifier
            .draggableHandle(
                onDragStopped = onDragStopped,
            )
            .padding(DS.Spacing.sm),
    )
}

@Composable
private fun DownloadQueueItemMenu(
    onMove: (toTop: Boolean) -> Unit,
    onMoveSeries: (toTop: Boolean) -> Unit,
    onCancel: () -> Unit,
    onCancelSeries: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val closeMenu = { expanded = false }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = stringResource(MR.strings.action_menu),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = closeMenu) {
            DropdownMenuItem(
                text = { Text(stringResource(MR.strings.action_move_to_top)) },
                onClick = {
                    closeMenu()
                    onMove(true)
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(MR.strings.action_move_to_top_all_for_series)) },
                onClick = {
                    closeMenu()
                    onMoveSeries(true)
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(MR.strings.action_move_to_bottom)) },
                onClick = {
                    closeMenu()
                    onMove(false)
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(MR.strings.action_move_to_bottom_all_for_series)) },
                onClick = {
                    closeMenu()
                    onMoveSeries(false)
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(MR.strings.action_cancel)) },
                onClick = {
                    closeMenu()
                    onCancel()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(MR.strings.cancel_all_for_series)) },
                onClick = {
                    closeMenu()
                    onCancelSeries()
                },
            )
        }
    }
}
