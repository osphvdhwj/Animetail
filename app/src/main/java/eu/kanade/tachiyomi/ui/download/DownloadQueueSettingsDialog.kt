package eu.kanade.tachiyomi.ui.download

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import tachiyomi.domain.download.service.DownloadPreferences
import tachiyomi.domain.download.service.DownloadQueueSort
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

@Composable
internal fun DownloadQueueSettingsDialog(
    preferences: DownloadPreferences,
    onSort: (DownloadQueueSort) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val retryCount by preferences.downloadRetryCount.collectAsState()
    val notificationsEnabled by preferences.downloadNotificationsEnabled.collectAsState()
    val sortName by preferences.downloadQueueSort.collectAsState()
    val storedSort = DownloadQueueSort.values().firstOrNull { it.name == sortName } ?: DownloadQueueSort.ADDED_TIME
    var selectedSort by rememberSaveable(sortName) { mutableStateOf(storedSort) }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(stringResource(MR.strings.download_settings)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(MR.strings.pref_download_retry_count))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(retryCount.toString())
                    Slider(
                        modifier = Modifier.weight(1f),
                        value = retryCount.coerceIn(0, 5).toFloat(),
                        onValueChange = { preferences.downloadRetryCount.set(it.roundToInt().coerceIn(0, 5)) },
                        valueRange = 0f..5f,
                        steps = 4,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(stringResource(MR.strings.pref_download_notifications_enabled))
                    Switch(
                        checked = notificationsEnabled,
                        onCheckedChange = preferences.downloadNotificationsEnabled::set,
                    )
                }
                Text(stringResource(MR.strings.pref_download_queue_sort))
                DownloadQueueSort.values().forEach { sort ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = selectedSort == sort,
                            onClick = { selectedSort = sort },
                        )
                        Text(
                            text = stringResource(
                                when (sort) {
                                    DownloadQueueSort.ADDED_TIME -> MR.strings.download_sort_added_time
                                    DownloadQueueSort.TITLE -> MR.strings.download_sort_title
                                    DownloadQueueSort.SIZE -> MR.strings.download_sort_size
                                    DownloadQueueSort.PROGRESS -> MR.strings.download_sort_progress
                                },
                            ),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    preferences.downloadQueueSort.set(selectedSort.name)
                    onSort(selectedSort)
                    onDismissRequest()
                },
            ) {
                Text(stringResource(MR.strings.download_sort_queue))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(MR.strings.action_cancel))
            }
        },
    )
}
