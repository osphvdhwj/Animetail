package eu.kanade.tachiyomi.ui.download.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import coil3.compose.AsyncImage
import dev.zacsweers.metrox.viewmodel.metroViewModel
import eu.kanade.presentation.util.Screen as VoyagerScreen
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedItem
import eu.kanade.tachiyomi.ui.download.library.model.DownloadedTitleDetails
import eu.kanade.tachiyomi.ui.download.library.model.DownloadsState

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
    val state by viewModel.details(anime, titleId).collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (anime) "Downloaded episodes" else "Downloaded chapters") },
                navigationIcon = {
                    IconButton(onClick = navigator::pop) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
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
                androidx.compose.material3.TextButton(onClick = viewModel::retry) { Text("Retry") }
            }

            is DownloadsState.Ready -> {
                val details = result.data
                if (details == null) {
                    Box(
                        Modifier.fillMaxSize().padding(padding).padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("This downloaded title is no longer available.")
                    }
                } else {
                    DownloadedTitleDetailList(details, anime, Modifier.padding(padding))
                }
            }
        }
    }
}

@Composable
private fun DownloadedTitleDetailList(
    details: DownloadedTitleDetails,
    anime: Boolean,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "title-header") {
            Card(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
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
                        Text(
                            details.title.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            details.title.sourceName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            "${details.items.size} ${if (anime) "episodes" else "chapters"} downloaded",
                            style = MaterialTheme.typography.labelLarge,
                        )
                        details.title.bytes?.let {
                            Text(formatDownloadBytes(it), style = MaterialTheme.typography.bodySmall)
                        }
                    }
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
                DownloadedTitleItemRow(item, anime)
            }
        }
    }
}

@Composable
private fun DownloadedTitleItemRow(item: DownloadedItem, anime: Boolean) {
    Card(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val thumbnail = item.file?.videoUri ?: item.file?.firstPageUri
            if (thumbnail != null) {
                AsyncImage(
                    model = thumbnail,
                    contentDescription = null,
                    modifier = Modifier.size(width = 104.dp, height = 68.dp),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Box(
                    Modifier.size(width = 104.dp, height = 68.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(if (anime) "VIDEO" else "PAGE", style = MaterialTheme.typography.labelSmall)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(item.name, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    when {
                        item.finished -> "Completed"
                        item.started -> if (anime) "In progress · ${formatDownloadDuration(item.position)}" else "In progress"
                        else -> "Not started"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val metadata = buildList {
                    item.file?.let { add(formatDownloadBytes(it.bytes)) }
                    if (anime) item.durationMs?.takeIf { it > 0 }?.let { add(formatDownloadDuration(it)) }
                    item.scanlator?.takeIf(String::isNotBlank)?.let(::add)
                }
                if (metadata.isNotEmpty()) {
                    Text(metadata.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

private fun formatDownloadDuration(milliseconds: Long): String {
    val seconds = (milliseconds / 1000).coerceAtLeast(0)
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val remainder = seconds % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, remainder) else "%d:%02d".format(minutes, remainder)
}
