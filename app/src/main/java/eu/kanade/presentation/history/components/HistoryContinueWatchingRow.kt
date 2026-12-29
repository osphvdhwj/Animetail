package eu.kanade.presentation.history.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import tachiyomi.presentation.core.components.material.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.design.bouncyClickable
import eu.kanade.presentation.entries.components.ItemCover

internal data class HistoryContinueWatchingItem(
    val key: String,
    val title: String,
    val subtitle: String,
    val coverData: Any?,
    val progress: Float?,
    val onClick: () -> Unit,
)

@Composable
internal fun HistoryContinueWatchingRow(
    items: List<HistoryContinueWatchingItem>,
    heading: String,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = DS.Spacing.sm),
        verticalArrangement = Arrangement.spacedBy(DS.Spacing.sm),
    ) {
        Text(
            text = heading,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = DS.Spacing.lg),
            color = MaterialTheme.colorScheme.onSurface,
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(DS.Spacing.sm),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = DS.Spacing.lg),
        ) {
            items(items, key = { it.key }) { item ->
                Surface(
                    modifier = Modifier
                        .width(224.dp)
                        .bouncyClickable(onClick = item.onClick),
                    shape = DS.radiusMedium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Row(
                        modifier = Modifier.padding(DS.Spacing.sm),
                        horizontalArrangement = Arrangement.spacedBy(DS.Spacing.sm),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 56.dp, height = 76.dp)
                                .clip(DS.radiusSmall),
                        ) {
                            ItemCover.Book(
                                modifier = Modifier.fillMaxSize(),
                                data = item.coverData,
                            )
                            if (item.progress != null && item.progress > 0f) {
                                Box(
                                    modifier = Modifier
                                        .align(androidx.compose.ui.Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(item.progress.coerceIn(0f, 1f))
                                            .height(3.dp)
                                            .background(MaterialTheme.colorScheme.primary),
                                    )
                                }
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = item.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

internal fun shouldShowHistoryContinueRow(
    selectionMode: Boolean,
    items: List<HistoryContinueWatchingItem>,
): Boolean = !selectionMode && items.isNotEmpty()
