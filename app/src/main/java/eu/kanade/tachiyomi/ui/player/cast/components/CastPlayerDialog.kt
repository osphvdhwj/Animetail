package eu.kanade.tachiyomi.ui.player.cast.components

import eu.kanade.presentation.design.DS
import eu.kanade.tachiyomi.R
import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import eu.kanade.presentation.components.AlertDialog
import androidx.compose.material3.Icon
import tachiyomi.presentation.core.components.AppIconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.google.android.gms.cast.framework.media.RemoteMediaClient
import eu.kanade.presentation.theme.TachiyomiTheme
import eu.kanade.tachiyomi.ui.player.CastManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.components.material.TextButton
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun CastPlayerDialog(
    castManager: CastManager,
    onDismiss: () -> Unit,
) {
    val mediaInfo = castManager.currentMedia.collectAsState()
    var client by remember { mutableStateOf<RemoteMediaClient?>(null) }
    val isPlaying by castManager.isPlaying.collectAsState()
    val volume = castManager.volume.collectAsState()
    val orientation = LocalConfiguration.current.orientation

    LaunchedEffect(Unit) {
        while (isActive) {
            castManager.castSession?.remoteMediaClient?.let { remoteClient ->
                client = remoteClient
            }
            delay(200)
        }
    }

    TachiyomiTheme {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(mediaInfo.value?.title ?: "") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(DS.Spacing.sm),
                ) {
                    if (orientation == Configuration.ORIENTATION_PORTRAIT) {
                        if (!mediaInfo.value?.thumbnail.isNullOrEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(DS.Size.playerCastDialogWidth),
                            ) {
                                AsyncImage(
                                    model = mediaInfo.value?.thumbnail,
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }

                    Text(
                        text = mediaInfo.value?.subtitle ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        AppIconButton(onClick = { castManager.previousVideo() }) {
                            Icon(Icons.Default.SkipPrevious, stringResource(TLMR.strings.cast_previous_video))
                        }
                        AppIconButton(onClick = { castManager.seekRelative(-30) }) {
                            Icon(Icons.Default.FastRewind, stringResource(TLMR.strings.cast_rewind_30s))
                        }
                        AppIconButton(
                            onClick = {
                                client?.let { remoteClient ->
                                    if (isPlaying) remoteClient.pause() else remoteClient.play()
                                }
                            },
                        ) {
                            Icon(
                                if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                stringResource(if (isPlaying) TLMR.strings.cast_pause else TLMR.strings.cast_play),
                            )
                        }
                        AppIconButton(onClick = { castManager.seekRelative(30) }) {
                            Icon(Icons.Default.FastForward, stringResource(TLMR.strings.cast_forward_30s))
                        }
                        AppIconButton(onClick = { castManager.nextVideo() }) {
                            Icon(Icons.Default.SkipNext, stringResource(TLMR.strings.cast_next_video))
                        }
                    }

                    Column {
                        Text(
                            text = "${stringResource(TLMR.strings.cast_volume)}: ${(volume.value * 100).toInt()}%",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(horizontal = DS.Spacing.lg),
                        )
                        Slider(
                            value = volume.value,
                            onValueChange = { castManager.setVolume(it) },
                            valueRange = 0f..1f,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = DS.Spacing.lg),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismiss) {
                    Text(text = LocalContext.current.getString(android.R.string.ok))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        castManager.endSession()
                        onDismiss()
                    },
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = stringResource(TLMR.strings.cast_end_session),
                            modifier = Modifier.padding(end = DS.Spacing.sm),
                        )
                        Text(text = stringResource(TLMR.strings.cast_end_session))
                    }
                }
            },
        )
    }
}
