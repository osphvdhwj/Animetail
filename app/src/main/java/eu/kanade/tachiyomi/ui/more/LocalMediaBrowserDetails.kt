package eu.kanade.tachiyomi.ui.more

import eu.kanade.presentation.design.DS

import android.text.format.Formatter
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.util.Date

internal data class LocalMediaBrowserDetailItem(
    val name: String,
    val mimeType: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val modifiedSeconds: Long,
    val uri: String,
    val sizeAvailable: Boolean = true,
)

internal data class LocalMediaBrowserDetailsSummary(
    val itemCount: Int,
    val folderCount: Int,
    val fileCount: Int,
    val knownSizeBytes: Long,
    val unknownSizeCount: Int,
    val mimeTypes: List<String>,
    val latestModifiedSeconds: Long?,
)

internal object LocalMediaBrowserDetailsPolicy {
    fun summarize(items: List<LocalMediaBrowserDetailItem>): LocalMediaBrowserDetailsSummary {
        var totalSize = 0L
        var unknownSizeCount = 0
        items.forEach { item ->
            if (item.isDirectory) {
                // Folder sizes are not reported as aggregate file sizes.
            } else if (!item.sizeAvailable || item.sizeBytes < 0L) {
                unknownSizeCount++
            } else if (Long.MAX_VALUE - totalSize < item.sizeBytes) {
                totalSize = Long.MAX_VALUE
            } else {
                totalSize += item.sizeBytes
            }
        }
        return LocalMediaBrowserDetailsSummary(
            itemCount = items.size,
            folderCount = items.count { it.isDirectory },
            fileCount = items.count { !it.isDirectory },
            knownSizeBytes = totalSize,
            unknownSizeCount = unknownSizeCount,
            mimeTypes = items.filterNot { it.isDirectory }
                .map { it.mimeType.takeIf(String::isNotBlank) ?: "application/octet-stream" }
                .distinct()
                .sorted(),
            latestModifiedSeconds = items.map { it.modifiedSeconds }.filter { it > 0L }.maxOrNull(),
        )
    }
}

@Composable
internal fun LocalMediaBrowserDetails(
    items: List<LocalMediaBrowserDetailItem>,
    location: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val summary = LocalMediaBrowserDetailsPolicy.summarize(items)
    Column(modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState())) {
        Text(
            "${summary.itemCount} selected · ${summary.folderCount} folders · ${summary.fileCount} files",
            style = MaterialTheme.typography.titleSmall,
        )
        Text(
            "Known file size: ${Formatter.formatShortFileSize(context, summary.knownSizeBytes)}" +
                if (summary.unknownSizeCount > 0) " · ${summary.unknownSizeCount} unavailable" else "",
            style = MaterialTheme.typography.bodySmall,
        )
        if (summary.mimeTypes.isNotEmpty()) {
            Text(
                "Types: ${summary.mimeTypes.joinToString(", ")}",
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Text(
            "Latest modified: ${summary.latestModifiedSeconds?.let { DateFormat.getDateTimeInstance().format(Date(it * 1000L)) } ?: "Unavailable"}",
            style = MaterialTheme.typography.bodySmall,
        )
        Text(
            "Location: ${location.ifBlank { "Unavailable" }}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(DS.Spacing.md))
        items.take(20).forEach { item ->
            Text(item.name, style = MaterialTheme.typography.titleSmall)
            Text(
                if (item.isDirectory) "Folder" else item.mimeType.ifBlank { "Unknown type" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "Size: ${if (!item.isDirectory && item.sizeAvailable && item.sizeBytes >= 0L) Formatter.formatShortFileSize(context, item.sizeBytes) else "Unavailable"}",
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                "Modified: ${if (item.modifiedSeconds > 0L) DateFormat.getDateTimeInstance().format(Date(item.modifiedSeconds * 1000L)) else "Unavailable"}",
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                "URI: ${item.uri}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(DS.Spacing.sm))
        }
        if (items.size > 20) {
            Text("Showing first 20 of ${items.size} selected items", style = MaterialTheme.typography.bodySmall)
        }
    }
}
