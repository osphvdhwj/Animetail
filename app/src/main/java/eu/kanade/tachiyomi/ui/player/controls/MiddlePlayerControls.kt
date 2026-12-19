package eu.kanade.tachiyomi.ui.player.controls

import eu.kanade.presentation.design.bouncyPress

import eu.kanade.presentation.design.DS
import tachiyomi.core.common.i18n.stringResource
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.player.controls.components.ControlsButton
import eu.kanade.tachiyomi.ui.player.controls.components.ControlsSurface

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
    val context = LocalContext.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DS.Spacing.xxl),
    ) {
        AnimatedVisibility(
            visible = controlsShown && !areControlsLocked && gestureSeekAmount == null,
            enter = enter,
            exit = exit,
        ) {
            ControlsButton(
                icon = Icons.Filled.SkipPrevious,
                title = context.stringResource(AYMR.strings.action_previous_episode),
                onClick = onSkipPrevious,
                buttonSize = 56.dp,
                iconSize = 28.dp,
                enabled = hasPrevious,
            )
        }

        val icon = AnimatedImageVector.animatedVectorResource(R.drawable.anim_play_to_pause)
        val interaction = remember { MutableInteractionSource() }
        val clickEvent = LocalPlayerButtonsClickEvent.current
        when {
            gestureSeekAmount != null -> {
                // SeekPlayerUpdate renders at top-center in mpvEx layout.
            }

            (isLoading || isLoadingEpisode) && showLoadingCircle -> {
                ControlsSurface(
                    modifier = Modifier.size(64.dp),
                    shape = CircleShape,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(36.dp),
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 3.5.dp,
                        )
                    }
                }
            }

            else -> {
                AnimatedVisibility(
                    visible = controlsShown && !areControlsLocked,
                    enter = enter,
                    exit = exit,
                ) {
                    ControlsSurface(
                        modifier = Modifier.size(64.dp),
                        shape = CircleShape,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .bouncyPress(interactionSource = interaction)
                                .clickable(
                                    interactionSource = interaction,
                                    indication = ripple(bounded = true),
                                    onClickLabel = context.stringResource(if (paused) AYMR.strings.action_play else MR.strings.action_pause),
                                    onClick = {
                                        clickEvent()
                                        onPlayPauseClick()
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                painter = rememberAnimatedVectorPainter(icon, !paused),
                                modifier = Modifier.size(DS.Spacing.xxxl),
                                contentDescription = null,
                                colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurface),
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = controlsShown && !areControlsLocked && gestureSeekAmount == null,
            enter = enter,
            exit = exit,
        ) {
            ControlsButton(
                icon = Icons.Filled.SkipNext,
                title = context.stringResource(AYMR.strings.action_next_episode),
                onClick = onSkipNext,
                buttonSize = 56.dp,
                iconSize = 28.dp,
                enabled = hasNext,
            )
        }
    }
}
