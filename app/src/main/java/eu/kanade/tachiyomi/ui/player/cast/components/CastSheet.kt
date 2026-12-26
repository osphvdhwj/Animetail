package eu.kanade.tachiyomi.ui.player.cast.components

import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.i18n.tail.TLMR
import kotlinx.coroutines.delay
import eu.kanade.presentation.design.DS
import android.annotation.SuppressLint
import eu.kanade.presentation.design.bouncyClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.player.components.PlayerSheet
import eu.kanade.tachiyomi.ui.player.CastManager
import eu.kanade.tachiyomi.ui.player.PlayerViewModel
import eu.kanade.tachiyomi.ui.player.cast.CastBackend
import eu.kanade.tachiyomi.ui.player.cast.components.google.GoogleCastSheet
import eu.kanade.tachiyomi.ui.player.cast.components.sheet.DirectCastDeviceSheet

/**
 * Picks the cast device and, once connected, leads to its controls. Each backend has its own sheet.
 *
 * @param viewModel the player's, to send its video or another quality; null outside the player.
 */
@Composable
fun CastSheet(
    castManager: CastManager,
    viewModel: PlayerViewModel?,
    onDismissRequest: () -> Unit,
) {
    val devices by castManager.availableDevices.collectAsState()
    val castState by castManager.castState.collectAsState()
    var showQualityDialog by remember { mutableStateOf(false) }
    var showPlayerDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        castManager.startDeviceDiscovery()
    }

    LaunchedEffect(castState) {
        if (castState == CastManager.CastState.CONNECTING) {
            delay(2000)
            if (castState != CastManager.CastState.CONNECTED) {
                castManager.startDeviceDiscovery()
            }
        }
    }

    PlayerSheet(
        onDismissRequest = onDismissRequest,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(DS.Spacing.lg),
        ) {
                Text(
                    text = stringResource(TLMR.strings.cast_available_devices),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = DS.Spacing.sm),
                )
                LazyColumn(
                    modifier = Modifier.height(DS.Size.playerCastArtworkSize),
                ) {
                    items(devices) { device ->
                        ListItem(
                            leadingContent = {
                                Icon(
                                    if (device.isConnected) {
                                        Icons.Default.CastConnected
                                    } else {
                                        Icons.Default.Cast
                                    },
                                    contentDescription = null,
                                    tint = if (device.isConnected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                            },
                            modifier = Modifier.bouncyClickable(shape = DS.radiusCard) {
                                if (device.isConnected) {
                                    showPlayerDialog = true
                                } else {
                                    castManager.connectToDevice(device.id)
                                }
                            },
                        ) {
                            Text(
                                text = device.name,
                                style = if (device.isConnected) {
                                    MaterialTheme.typography.bodyLarge.copy(
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                } else {
                                    MaterialTheme.typography.bodyLarge
                                },
                            )
                        }
                    }
                }

                if (castState == CastManager.CastState.CONNECTED) {
                    Spacer(modifier = Modifier.height(DS.Spacing.sm))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(DS.Spacing.sm),
                    ) {
                        FilledTonalButton(
                            onClick = { showQualityDialog = true },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = DS.Spacing.sm),
                        ) {
                            Text(stringResource(TLMR.strings.cast_select_quality))
                        }
                        FilledTonalButton(
                            onClick = { showPlayerDialog = true },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = DS.Spacing.sm),
                        ) {
                            Text(stringResource(TLMR.strings.cast_media_info))
                        }
                    }

                    val queueItems by castManager.queueItems.collectAsState()
                    if (queueItems.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(DS.Spacing.sm))
                        Text(
                            text = stringResource(TLMR.strings.queue),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        LazyColumn(
                            modifier = Modifier.height(DS.Size.playerCastArtworkSize),
                            verticalArrangement = Arrangement.spacedBy(DS.Spacing.xs),
                        ) {
                            items(queueItems) { item ->
                                QueueItemRow(item = item, castManager = castManager)
                            }
                        }
                    }
                }
            }
        }

    if (castState == CastManager.CastState.CONNECTED) {
        if (showQualityDialog && viewModel != null) {
            CastQualityDialog(
                viewModel = viewModel,
                castManager = castManager,
                onDismiss = { showQualityDialog = false },
            )
        }
        if (showPlayerDialog) {
            CastPlayerDialog(
                castManager = castManager,
                onDismiss = { showPlayerDialog = false },
            )
        }
    }
}
