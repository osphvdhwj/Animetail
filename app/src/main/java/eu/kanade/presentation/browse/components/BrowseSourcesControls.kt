package eu.kanade.presentation.browse.components

import eu.kanade.presentation.design.DS

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import tachiyomi.presentation.core.components.AppIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.ui.graphics.Color
import tachiyomi.presentation.core.design.LocalIosMode
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
    val iosMode = LocalIosMode.current.enabled
    Row(modifier = modifier.fillMaxWidth().padding(horizontal = DS.Spacing.lg, vertical = DS.Spacing.sm)) {
        if (iosMode) {
            // iOS Mode: rounded neutral filled surface instead of a sharp outlined rectangle.
            TextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.weight(1f),
                singleLine = true,
                shape = DS.radiusMedium,
                placeholder = { Text(stringResource(MR.strings.browse_source_search)) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,
                    cursorColor = MaterialTheme.colorScheme.primary,
                ),
            )
        } else {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.weight(1f),
                singleLine = true,
                placeholder = { Text(stringResource(MR.strings.browse_source_search)) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            )
        }
        AppIconButton(onClick = { expanded = true }) {
            Icon(Icons.Rounded.Sort, contentDescription = stringResource(MR.strings.browse_source_sort))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text(stringResource(MR.strings.browse_source_sort_name)) }, onClick = {
                onSortChange(SourcePreferences.BrowseSourceSort.NAME)
                expanded = false
            })
            DropdownMenuItem(text = { Text(stringResource(MR.strings.browse_source_sort_language)) }, onClick = {
                onSortChange(SourcePreferences.BrowseSourceSort.LANGUAGE)
                expanded = false
            })
            DropdownMenuItem(text = { Text(stringResource(MR.strings.browse_source_sort_pinned_first)) }, onClick = {
                onSortChange(SourcePreferences.BrowseSourceSort.PINNED_FIRST)
                expanded = false
            })
        }
    }
}
