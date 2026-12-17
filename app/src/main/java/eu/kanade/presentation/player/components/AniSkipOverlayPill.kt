package eu.kanade.presentation.player.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.design.bouncyCombinedClickable
import eu.kanade.presentation.design.playerFrostedGlass
import eu.kanade.tachiyomi.animesource.model.TimeStamp
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun AniSkipOverlayPill(
    visible: Boolean,
    timeStamp: TimeStamp?,
    onSkipClick: () -> Unit,
    onSkipLongClick: () -> Unit = {},
    skipLabel: String? = null,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible && timeStamp != null,
        enter = fadeIn(DS.Motion.fast()) + scaleIn(initialScale = 0.85f, animationSpec = DS.Motion.pop()),
        exit = fadeOut(DS.Motion.fast()) + scaleOut(targetScale = 0.85f),
        modifier = modifier,
    ) {
        val labelText = skipLabel ?: timeStamp?.let {
            stringResource(AYMR.strings.player_skip_action, it.name)
        } ?: ""

        Box(
            modifier = Modifier
                .playerFrostedGlass(shape = DS.radiusPill, alpha = 0.84f)
                .bouncyCombinedClickable(
                    shape = DS.radiusPill,
                    onClick = onSkipClick,
                    onLongClick = onSkipLongClick,
                ),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = DS.Spacing.skipPillHorizontal, vertical = DS.Spacing.skipPillVertical),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(DS.Size.skipPillLeadingIcon)
                        .clip(DS.radiusSmall)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.FastForward,
                        contentDescription = labelText,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(DS.Size.skipPillLeadingIconGlyph),
                    )
                }

                Spacer(modifier = Modifier.width(DS.Spacing.skipPillIconGap))

                Text(
                    text = labelText,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = DS.TypeScale.body,
                    ),
                    color = Color.White,
                )

                Spacer(modifier = Modifier.width(DS.Spacing.skipPillTrailingGap))

                Icon(
                    imageVector = Icons.Default.SkipNext,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(DS.Size.skipPillTrailingIcon),
                )
            }
        }
    }
}
