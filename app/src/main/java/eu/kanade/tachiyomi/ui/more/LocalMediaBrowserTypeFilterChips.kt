package eu.kanade.tachiyomi.ui.more

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import tachiyomi.presentation.core.components.material.padding

/** Always-visible, horizontally scrollable file-type filters for the SAF browser. */
@Composable
internal fun LocalMediaBrowserTypeFilterChips(
    selectedFilter: String,
    enabled: Boolean,
    onSelect: (String) -> Unit,
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState())
            .padding(horizontal = MaterialTheme.padding.medium, vertical = MaterialTheme.padding.extraSmall),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.small),
    ) {
        LocalMediaBrowserTypeFilterPolicy.filters.forEach { filter ->
            FilterChip(
                selected = selectedFilter == filter.key,
                onClick = { onSelect(filter.key) },
                enabled = enabled,
                label = { Text(filter.label) },
            )
        }
    }
}
