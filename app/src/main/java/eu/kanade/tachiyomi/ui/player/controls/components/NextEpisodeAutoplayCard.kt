package eu.kanade.tachiyomi.ui.player.controls.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.design.DS
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource

/**
 * Next Episode Autoplay Card overlay aligned with the Material 3 video player HUD style.
 */
@Composable
fun NextEpisodeAutoplayCard(
    isVisible: Boolean,
    nextEpisodeTitle: String,
    countdownSeconds: Int,
    totalSeconds: Int = 20,
    onPlayNext: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = isVisible,
        enter = slideInVertically(animationSpec = DS.Motion.emphasized(), initialOffsetY = { it / 2 }) +
            fadeIn(DS.Motion.fast()),
        exit = slideOutVertically(animationSpec = DS.Motion.emphasized(), targetOffsetY = { it / 2 }) +
            fadeOut(DS.Motion.fast()),
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .widthIn(min = 240.dp, max = 300.dp)
                .clip(DS.radiusCard)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f), DS.radiusCard),
        ) {
            Column(
                modifier = Modifier.padding(DS.Spacing.playerHudHorizontal),
                verticalArrangement = Arrangement.spacedBy(DS.Spacing.sm),
            ) {
                // Header row with countdown and dismiss
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(DS.Spacing.compact),
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(DS.Spacing.skipPillTrailingGap),
                        )
                        Text(
                            text = "Up Next in ${countdownSeconds}s",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 40.dp, minHeight = 40.dp)
                            .size(DS.Spacing.xxxl),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(MR.strings.action_cancel),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(DS.Spacing.lg),
                        )
                    }
                }

                // Episode title
                Text(
                    text = nextEpisodeTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                // Countdown Progress Bar
                val progress = if (totalSeconds > 0) {
                    (totalSeconds - countdownSeconds).toFloat() / totalSeconds
                } else {
                    0f
                }

                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(DS.Spacing.xs)
                        .clip(DS.radiusPill),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )

                Spacer(modifier = Modifier.height(DS.Spacing.xxs))

                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DS.Spacing.sm),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        shape = DS.radiusPill,
                        contentPadding = PaddingValues(vertical = DS.Spacing.compact),
                    ) {
                        Text(
                            text = stringResource(MR.strings.action_cancel),
                            fontSize = 12.sp,
                        )
                    }

                    Button(
                        onClick = onPlayNext,
                        modifier = Modifier.weight(1f),
                        shape = DS.radiusPill,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        contentPadding = PaddingValues(vertical = DS.Spacing.compact),
                    ) {
                        Text(
                            text = "Play Now",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }
    }
}
