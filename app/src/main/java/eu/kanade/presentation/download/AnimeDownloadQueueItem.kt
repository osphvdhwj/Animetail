package eu.kanade.presentation.download

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.presentation.design.DS
import eu.kanade.tachiyomi.data.download.anime.model.AnimeDownload
import eu.kanade.tachiyomi.ui.download.anime.AnimeDownloadQueueSummary
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * The text of an anime download queue row: titles, progress bar and what the download is doing.
 */
@Composable
fun AnimeDownloadItemBody(
    download: AnimeDownload,
    modifier: Modifier = Modifier,
) {
    val status by download.statusFlow.collectAsState()
    val progress by download.progressFlow.collectAsState()
    val fraction = if (progress >= 0) progress / 100f else null

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(DS.Spacing.xs),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(DS.Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = download.anime.title,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium,
            )
            if (status == AnimeDownload.State.DOWNLOADING && fraction != null) {
                Text(
                    text = "${(fraction * 100).toInt()}%",
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
        Text(
            text = download.episode.name,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodySmall,
        )
        DownloadProgressBar(status, fraction)
        statusText(status)?.let { text ->
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DownloadProgressBar(status: AnimeDownload.State, fraction: Float?) {
    val modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = DS.Spacing.xs)
    val animated by animateFloatAsState(fraction ?: 0f, label = "progress")
    when {
        status == AnimeDownload.State.DOWNLOADED -> LinearProgressIndicator(progress = { 1f }, modifier = modifier)

        fraction != null -> LinearProgressIndicator(progress = { animated }, modifier = modifier)

        status == AnimeDownload.State.DOWNLOADING -> LinearProgressIndicator(modifier = modifier)
    }
}

@Composable
private fun statusText(status: AnimeDownload.State): String? = when (status) {
    AnimeDownload.State.QUEUE -> stringResource(TLMR.strings.download_state_queued)
    AnimeDownload.State.DOWNLOADING -> stringResource(TLMR.strings.download_state_starting)
    AnimeDownload.State.ERROR -> stringResource(AYMR.strings.download_error)
    else -> null
}

/**
 * Counts of the anime queue, shown above the list.
 */
@Composable
fun AnimeDownloadQueueSummaryCard(
    summary: AnimeDownloadQueueSummary,
    modifier: Modifier = Modifier,
) {
    if (summary.downloading == 0 && summary.queued == 0 && summary.failed == 0) return

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = DS.Spacing.md, vertical = DS.Spacing.xs),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(
            modifier = Modifier.padding(DS.Spacing.md),
            horizontalArrangement = Arrangement.spacedBy(DS.Spacing.lg),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (summary.downloading > 0) {
                SummaryCount(
                    label = stringResource(TLMR.strings.download_queue_status_downloading),
                    count = summary.downloading,
                )
            }
            if (summary.queued > 0) {
                SummaryCount(
                    label = stringResource(TLMR.strings.download_state_queued),
                    count = summary.queued,
                )
            }
            if (summary.failed > 0) {
                SummaryCount(
                    label = stringResource(AYMR.strings.download_error),
                    count = summary.failed,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun SummaryCount(
    label: String,
    count: Int,
    color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.primary,
) {
    Column {
        Text(
            text = count.toString(),
            color = color,
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelSmall,
        )
    }
}
