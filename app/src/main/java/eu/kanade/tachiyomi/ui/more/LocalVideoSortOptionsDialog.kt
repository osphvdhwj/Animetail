package eu.kanade.tachiyomi.ui.more

import eu.kanade.presentation.design.DS

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import eu.kanade.presentation.components.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import tachiyomi.i18n.MR
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

internal enum class LocalVideoSortField { TITLE, DATE, SIZE }

enum class LocalVideoViewMode { ALBUM, TREE }

internal data class LocalVideoSortSelection(
    val field: LocalVideoSortField,
    val ascending: Boolean,
) {
    fun toPreferenceValue(): String = "${field.name.lowercase()}_${if (ascending) "asc" else "desc"}"

    fun toLibraryOrderKey(): String = when (field) {
        LocalVideoSortField.TITLE -> if (ascending) "name" else "name_desc"
        LocalVideoSortField.DATE -> if (ascending) "oldest" else "recent"
        LocalVideoSortField.SIZE -> if (ascending) "smallest" else "size"
    }

    companion object {
        val Saver: Saver<LocalVideoSortSelection, String> = Saver(
            save = { it.toPreferenceValue() },
            restore = { fromPreference(it, "title_asc") },
        )

        fun fromPreference(value: String, fallback: String): LocalVideoSortSelection {
            val selected = value.ifBlank { fallback }
            val parts = selected.lowercase().split('_')
            val field = when (parts.firstOrNull()) {
                "date", "recent", "oldest", "recent_desc" -> LocalVideoSortField.DATE
                "size", "smallest" -> LocalVideoSortField.SIZE
                "title", "name", "name_desc" -> LocalVideoSortField.TITLE
                else -> LocalVideoSortField.TITLE
            }
            val ascending = when (selected.lowercase()) {
                "title_desc", "name_desc", "date_desc", "recent", "size_desc", "size" -> false
                "date_asc", "oldest", "size_asc", "smallest", "name", "title_asc" -> true
                "recent_desc", "oldest_desc" -> false
                else -> true
            }
            return LocalVideoSortSelection(field, ascending)
        }
    }
}

@Composable
internal fun LocalVideoSortDialog(
    folderSort: LocalVideoSortSelection,
    videoSort: LocalVideoSortSelection,
    ascending: Boolean,
    viewMode: LocalVideoViewMode,
    gridView: Boolean,
    folderGridColumns: Int,
    videoGridColumns: Int,
    folderFields: Set<String>,
    videoFields: Set<String>,
    onFolderSortChange: (LocalVideoSortField) -> Unit,
    onVideoSortChange: (LocalVideoSortField) -> Unit,
    onDirectionChange: (Boolean) -> Unit,
    onViewModeChange: (LocalVideoViewMode) -> Unit,
    onLayoutChange: (Boolean) -> Unit,
    onFolderGridColumnsChange: (Int) -> Unit,
    onVideoGridColumnsChange: (Int) -> Unit,
    onFolderFieldsChange: (Set<String>) -> Unit,
    onVideoFieldsChange: (Set<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val sortOptions = listOf(
        LocalVideoSortField.TITLE to stringResource(TLMR.strings.local_video_sort_title),
        LocalVideoSortField.DATE to stringResource(TLMR.strings.local_video_sort_date),
        LocalVideoSortField.SIZE to stringResource(TLMR.strings.local_video_sort_size),
    )
    val folderFieldOptions = listOf(
        "full_name" to stringResource(TLMR.strings.local_video_field_full_name),
        "path" to stringResource(TLMR.strings.local_video_field_path),
        "total_videos" to stringResource(TLMR.strings.local_video_field_total_videos),
        "total_duration" to stringResource(TLMR.strings.local_video_field_total_duration),
        "folder_size" to stringResource(TLMR.strings.local_video_field_folder_size),
        "date" to stringResource(TLMR.strings.local_video_field_date),
    )
    val videoFieldOptions = listOf(
        "full_name" to stringResource(TLMR.strings.local_video_field_full_name),
        "path" to stringResource(TLMR.strings.local_video_field_path),
        "codec" to stringResource(TLMR.strings.local_video_field_codec),
        "resolution" to stringResource(TLMR.strings.local_video_field_resolution),
        "size" to stringResource(TLMR.strings.local_video_field_size),
        "duration" to stringResource(TLMR.strings.local_video_field_duration),
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(TLMR.strings.local_video_sort_view_options)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(DS.Spacing.lg),
            ) {
                OptionSection(stringResource(TLMR.strings.local_video_sort_folders)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(DS.Spacing.sm)) {
                        sortOptions.forEach { (field, label) ->
                            FilterChip(selected = folderSort.field == field, onClick = { onFolderSortChange(field) }, label = { Text(label) })
                        }
                    }
                }
                OptionSection(stringResource(TLMR.strings.local_video_sort_videos)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(DS.Spacing.sm)) {
                        sortOptions.forEach { (field, label) ->
                            FilterChip(selected = videoSort.field == field, onClick = { onVideoSortChange(field) }, label = { Text(label) })
                        }
                    }
                }
                OptionSection("Sort direction") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(DS.Spacing.sm)) {
                        FilterChip(
                            selected = ascending,
                            onClick = { onDirectionChange(true) },
                            label = { Text(stringResource(TLMR.strings.local_video_sort_ascending)) },
                        )
                        FilterChip(
                            selected = !ascending,
                            onClick = { onDirectionChange(false) },
                            label = { Text(stringResource(TLMR.strings.local_video_sort_descending)) },
                        )
                    }
                }
                OptionSection(stringResource(TLMR.strings.local_video_view_mode)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(DS.Spacing.sm)) {
                        FilterChip(
                            selected = viewMode == LocalVideoViewMode.ALBUM,
                            onClick = { onViewModeChange(LocalVideoViewMode.ALBUM) },
                            label = { Text(stringResource(TLMR.strings.local_video_view_album)) },
                        )
                        FilterChip(
                            selected = viewMode == LocalVideoViewMode.TREE,
                            onClick = { onViewModeChange(LocalVideoViewMode.TREE) },
                            label = { Text(stringResource(TLMR.strings.local_video_view_tree)) },
                        )
                    }
                }
                OptionSection(stringResource(TLMR.strings.local_video_layout)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(DS.Spacing.sm)) {
                        FilterChip(
                            selected = !gridView,
                            onClick = { onLayoutChange(false) },
                            label = { Text(stringResource(TLMR.strings.local_video_layout_list)) },
                        )
                        FilterChip(
                            selected = gridView,
                            onClick = { onLayoutChange(true) },
                            label = { Text(stringResource(TLMR.strings.local_video_layout_grid)) },
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(DS.Spacing.xs)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(TLMR.strings.local_video_folder_grid_columns), style = MaterialTheme.typography.titleSmall)
                        Text(folderGridColumns.toString(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Slider(
                        value = folderGridColumns.toFloat(),
                        onValueChange = { onFolderGridColumnsChange(it.toInt().coerceIn(1, 10)) },
                        valueRange = 1f..10f,
                        steps = 8,
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(DS.Spacing.xs)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(stringResource(TLMR.strings.local_video_video_grid_columns), style = MaterialTheme.typography.titleSmall)
                        Text(videoGridColumns.toString(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Slider(
                        value = videoGridColumns.toFloat(),
                        onValueChange = { onVideoGridColumnsChange(it.toInt().coerceIn(1, 10)) },
                        valueRange = 1f..10f,
                        steps = 8,
                    )
                }
                OptionSection(stringResource(TLMR.strings.local_video_folder_fields)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(DS.Spacing.sm), verticalArrangement = Arrangement.spacedBy(DS.Spacing.xs)) {
                        folderFieldOptions.forEach { (key, label) ->
                            FilterChip(
                                selected = key in folderFields,
                                onClick = { onFolderFieldsChange(if (key in folderFields) folderFields - key else folderFields + key) },
                                label = { Text(label) },
                            )
                        }
                    }
                }
                OptionSection(stringResource(TLMR.strings.local_video_video_fields)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(DS.Spacing.sm), verticalArrangement = Arrangement.spacedBy(DS.Spacing.xs)) {
                        videoFieldOptions.forEach { (key, label) ->
                            FilterChip(
                                selected = key in videoFields,
                                onClick = { onVideoFieldsChange(if (key in videoFields) videoFields - key else videoFields + key) },
                                label = { Text(label) },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(MR.strings.action_close)) }
        },
    )
}

@Composable
private fun OptionSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        content()
    }
}
