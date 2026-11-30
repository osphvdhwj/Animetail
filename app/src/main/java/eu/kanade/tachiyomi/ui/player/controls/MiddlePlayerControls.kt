package eu.kanade.tachiyomi.ui.player.controls

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.design.bouncyPress
import eu.kanade.presentation.design.playerFrostedGlass
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.player.controls.components.ControlsButton
import `is`.xyz.mpv.Utils
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource
import kotlin.math.abs

@Composable
fun MiddlePlayerControls(
    // previous
    hasPrevious: Boolean,
    onSkipPrevious: () -> Unit,

    // middle
    isLoading: Boolean,
    isLoadingEpisode: Boolean,
    controlsShown: Boolean,
    areControlsLocked: Boolean,
    showLoadingCircle: Boolean,
    paused: Boolean,
    gestureSeekAmount: Pair<Int, Int>?,
    onPlayPauseClick: () -> Unit,

    // next
    hasNext: Boolean,
    onSkipNext: () -> Unit,

    enter: EnterTransition,
    exit: ExitTransition,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.padding.large),
    ) {
        AnimatedVisibility(
            visible = controlsShown && !areControlsLocked && gestureSeekAmount == null,
            enter = enter,
            exit = exit,
        ) {
            Box(
                modifier = Modifier
                    .playerFrostedGlass(shape = CircleShape, alpha = 0.48f),
                contentAlignment = Alignment.Center,
            ) {
                ControlsButton(
                    Icons.Filled.SkipPrevious,
                    onClick = onSkipPrevious,
                    iconSize = 32.dp,
                    horizontalSpacing = MaterialTheme.padding.medium,
                    enabled = hasPrevious,
                )
            }
        }

        val icon = AnimatedImageVector.animatedVectorResource(R.drawable.anim_play_to_pause)
        val interaction = remember { MutableInteractionSource() }
        when {
            gestureSeekAmount != null -> {
                Box(
                    modifier = Modifier
                        .playerFrostedGlass(shape = DS.radiusPill, alpha = 0.62f)
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(
                            AYMR.strings.player_gesture_seek_indicator,
                            if (gestureSeekAmount.second >= 0) '+' else '-',
                            Utils.prettyTime(abs(gestureSeekAmount.second)),
                            Utils.prettyTime(gestureSeekAmount.first + gestureSeekAmount.second),
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            (isLoading || isLoadingEpisode) && showLoadingCircle -> {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .playerFrostedGlass(shape = CircleShape, alpha = 0.50f),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(44.dp),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            else -> {
                AnimatedVisibility(
                    visible = controlsShown && !areControlsLocked,
                    enter = enter,
                    exit = exit,
                ) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .bouncyPress(pressedScale = 0.86f, interactionSource = interaction)
                            .playerFrostedGlass(shape = CircleShape, alpha = 0.54f)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = interaction,
                                indication = ripple(bounded = true),
                                onClick = onPlayPauseClick,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = rememberAnimatedVectorPainter(icon, !paused),
                            modifier = Modifier.size(40.dp),
                            contentDescription = null,
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = controlsShown && !areControlsLocked && gestureSeekAmount == null,
            enter = enter,
            exit = exit,
        ) {
            Box(
                modifier = Modifier
                    .playerFrostedGlass(shape = CircleShape, alpha = 0.48f),
                contentAlignment = Alignment.Center,
            ) {
                ControlsButton(
                    Icons.Filled.SkipNext,
                    onClick = onSkipNext,
                    iconSize = 32.dp,
                    horizontalSpacing = MaterialTheme.padding.medium,
                    enabled = hasNext,
                )
            }
        }
    }
}
