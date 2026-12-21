package eu.kanade.tachiyomi.ui.discover

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import eu.kanade.presentation.design.DS

/**
 * User-visible availability of a provider workspace, derived only from provider capabilities
 * and locally persisted data. A logged-out provider can still have a useful cached workspace.
 */
internal enum class TrackerProviderUiState {
    CONNECTED,
    DISCONNECTED,
    EMPTY,
    CACHED_OFFLINE,
    UNSUPPORTED,
    SYNC_ERROR,
}

internal fun resolveTrackerProviderUiState(
    isSupported: Boolean,
    isLoggedIn: Boolean,
    hasEntries: Boolean,
    syncError: String?,
): TrackerProviderUiState = when {
    !isSupported -> TrackerProviderUiState.UNSUPPORTED
    !syncError.isNullOrBlank() -> TrackerProviderUiState.SYNC_ERROR
    isLoggedIn && !hasEntries -> TrackerProviderUiState.EMPTY
    isLoggedIn -> TrackerProviderUiState.CONNECTED
    hasEntries -> TrackerProviderUiState.CACHED_OFFLINE
    else -> TrackerProviderUiState.DISCONNECTED
}

@Composable
internal fun TrackerProviderStateNotice(
    state: TrackerProviderUiState,
    providerName: String,
    syncError: String? = null,
    modifier: Modifier = Modifier,
) {
    if (state == TrackerProviderUiState.CONNECTED) return

    val message = when (state) {
        TrackerProviderUiState.CONNECTED -> return
        TrackerProviderUiState.DISCONNECTED -> "$providerName isn't connected. Connect it to sync changes."
        TrackerProviderUiState.EMPTY -> "No titles tracked on $providerName yet."
        TrackerProviderUiState.CACHED_OFFLINE ->
            "Not connected · showing saved $providerName data. Changes stay on this device until you reconnect."
        TrackerProviderUiState.UNSUPPORTED -> "$providerName doesn't support this feature."
        TrackerProviderUiState.SYNC_ERROR ->
            "Sync issue · ${syncError?.takeIf { it.isNotBlank() } ?: "the latest update failed"}"
    }
    val color = if (state == TrackerProviderUiState.SYNC_ERROR) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = DS.Spacing.screenHorizontal, vertical = DS.Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = color,
            fontWeight = if (state == TrackerProviderUiState.SYNC_ERROR) FontWeight.Medium else FontWeight.Normal,
        )
    }
}
