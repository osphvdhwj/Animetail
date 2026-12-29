package eu.kanade.tachiyomi.ui.more

import eu.kanade.presentation.design.DS

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Compact, accessible SAF path navigation with an abbreviated middle for deep folders. */
@Composable
internal fun LocalMediaBrowserBreadcrumbs(
    breadcrumbs: List<Pair<String, String>>,
    enabled: Boolean,
    onNavigate: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lastIndex = breadcrumbs.lastIndex
    Row(
        modifier = modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(DS.Spacing.xs),
    ) {
        LocalMediaBrowserBreadcrumbPolicy.visibleIndices(breadcrumbs.size).forEach { index ->
            if (index == null) {
                Text(
                    text = "…",
                    modifier = Modifier.alignByBaseline(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                val current = LocalMediaBrowserBreadcrumbPolicy.isCurrent(index, lastIndex)
                InputChip(
                    selected = current,
                    enabled = LocalMediaBrowserBreadcrumbPolicy.canNavigate(index, lastIndex, enabled),
                    onClick = { onNavigate(index) },
                    label = {
                        Text(
                            text = breadcrumbs[index].second,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                )
            }
        }
    }
}
