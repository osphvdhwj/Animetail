package eu.kanade.tachiyomi.ui.player.cast

import eu.kanade.presentation.design.DS
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.google.android.gms.cast.framework.media.RemoteMediaClient
import eu.kanade.presentation.design.bouncyClickable
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.player.CastManager
import tachiyomi.i18n.tail.TLMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun CastMiniController(
    castManager: CastManager,
    modifier: Modifier = Modifier,
    onControllerClick: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val currentMedia by castManager.currentMedia.collectAsState()
    val isPlaying by castManager.isPlaying.collectAsState()
    val currentPosition by castManager.positionSeconds.collectAsState()
    val duration by castManager.durationSeconds.collectAsState()

    CastMiniBar(
        title = currentMedia?.title.orEmpty(),
        subtitle = currentMedia?.subtitle.orEmpty(),
        thumbnail = currentMedia?.thumbnail,
        isPlaying = isPlaying,
        positionSeconds = currentPosition,
        durationSeconds = duration,
        onClick = {
            val direct = castManager.backend == CastBackend.DIRECT
            openCastControls(context, direct)
            if (!direct) (context as? ComponentActivity)?.overrideOpenTransition()
        },
        onPrevious = castManager::previousVideo,
        onSeekBack = { castManager.seekRelative(-10) },
        onTogglePlay = castManager::togglePlayPause,
        onSeekForward = { castManager.seekRelative(10) },
        onNext = castManager::nextVideo,
        modifier = modifier,
        tonalElevation = DS.elevationPlayerCast,
        shadowElevation = DS.elevationPlayerCast,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    onClick = {
                        context.startActivity(
                            Intent(context, ExpandedControlsActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        )
                        (context as? ComponentActivity)?.let { activity ->
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                                activity.overrideActivityTransition(
                                    android.app.Activity.OVERRIDE_TRANSITION_OPEN,
                                    R.anim.fade_in,
                                    R.anim.slide_out_up,
                                )
                            } else {
                                @Suppress("DEPRECATION")
                                activity.overridePendingTransition(
                                    R.anim.fade_in,
                                    R.anim.slide_out_up,
                                )
                            }
                        }
                    },
                ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(DS.Size.playerCastMiniControllerHeight)
                    .then(
                        if (onControllerClick != null) {
                            Modifier.bouncyClickable(onClick = onControllerClick)
                        } else {
                            Modifier
                        },
                    )
                    .padding(horizontal = DS.Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!currentMedia?.thumbnail.isNullOrEmpty()) {
                    Surface(
                        modifier = Modifier
                            .size(DS.Size.touchTarget)
                            .padding(end = DS.Spacing.sm),
                        shape = RoundedCornerShape(4.dp),
                    ) {
                        AsyncImage(
                            model = currentMedia?.thumbnail,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = currentMedia?.title.orEmpty(),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = currentMedia?.subtitle.orEmpty(),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Control buttons
                Row(
                    horizontalArrangement = Arrangement.spacedBy(DS.Spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = { castManager.previousVideo() },
                        modifier = Modifier.size(DS.Size.controlStandard),
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipPrevious,
                            contentDescription = "Previous",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.alpha(0.7f),
                        )
                    }

                    IconButton(
                        onClick = { castManager.seekRelative(-10) },
                        modifier = Modifier.size(DS.Size.controlStandard),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Replay10,
                            contentDescription = "Rewind 10s",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.alpha(0.7f),
                        )
                    }

                    IconButton(
                        onClick = {
                            client?.let { remoteClient ->
                                if (isPlaying) remoteClient.pause() else remoteClient.play()
                            }
                        },
                        modifier = Modifier.size(DS.Size.touchTarget),
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }

                    IconButton(
                        onClick = { castManager.seekRelative(10) },
                        modifier = Modifier.size(DS.Size.controlStandard),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Forward10,
                            contentDescription = "Forward 10s",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.alpha(0.7f),
                        )
                    }

                    IconButton(
                        onClick = { castManager.nextVideo() },
                        modifier = Modifier.size(DS.Size.controlStandard),
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = "Next",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.alpha(0.7f),
                        )
                    }
                }
            }

            if (duration > 0) {
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
            }
        }
    }
}
