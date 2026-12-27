package eu.kanade.presentation.browse.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import eu.kanade.domain.source.service.SourcePreferences
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun BrowseSourcesControls(
    query: String,
    onQueryChange: (String) -> Unit,
    onSortChange: (SourcePreferences.BrowseSourceSort) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Row(modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.weight(1f).testTag("browse-source-search"),
            singleLine = true,
            placeholder = { Text(stringResource(MR.strings.browse_source_search)) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
        )
        IconButton(onClick = { expanded = true }, modifier = Modifier.testTag("browse-source-sort")) {
            Icon(Icons.Outlined.Sort, contentDescription = stringResource(MR.strings.browse_source_sort))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                modifier = Modifier.testTag("browse-source-sort-name"),
                text = { Text(stringResource(MR.strings.browse_source_sort_name)) },
                onClick = {
                    onSortChange(SourcePreferences.BrowseSourceSort.NAME)
                    expanded = false
                },
            )
            DropdownMenuItem(
                modifier = Modifier.testTag("browse-source-sort-language"),
                text = { Text(stringResource(MR.strings.browse_source_sort_language)) },
                onClick = {
                    onSortChange(SourcePreferences.BrowseSourceSort.LANGUAGE)
                    expanded = false
                },
            )
            DropdownMenuItem(
                modifier = Modifier.testTag("browse-source-sort-pinned-first"),
                text = { Text(stringResource(MR.strings.browse_source_sort_pinned_first)) },
                onClick = {
                    onSortChange(SourcePreferences.BrowseSourceSort.PINNED_FIRST)
                    expanded = false
                },
            )
        }
    }
}
