package eu.kanade.tachiyomi.ui.more

import eu.kanade.presentation.design.DS

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import tachiyomi.presentation.core.components.material.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Compact, wrapping metadata badges shared by MediaStore and SAF cards. */
@Composable
internal fun LocalMediaBrowserMetadataChips(
    items: List<String>,
    maxItems: Int = Int.MAX_VALUE,
    modifier: Modifier = Modifier,
) {
    val visibleItems = LocalMediaBrowserCardMetadataPolicy.normalize(items, maxItems)
    if (visibleItems.isEmpty()) return
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(DS.Spacing.xs),
        verticalArrangement = Arrangement.spacedBy(DS.Spacing.xs),
    ) {
        visibleItems.forEach { label ->
            Surface(
                shape = MaterialTheme.shapes.extraSmall,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                )
            }
        }
    }
}
