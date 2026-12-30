package eu.kanade.tachiyomi.ui.player.controls

import eu.kanade.presentation.design.DS
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.ui.player.CastManager
import eu.kanade.tachiyomi.ui.player.cast.components.CastButton
import eu.kanade.tachiyomi.ui.player.controls.components.AutoPlaySwitch
import eu.kanade.tachiyomi.ui.player.controls.components.ControlsButton
import eu.kanade.tachiyomi.ui.player.controls.components.ControlsGroup
import eu.kanade.tachiyomi.ui.player.controls.components.ControlsSurface

@Composable
fun TopRightPlayerControls(
    // auto-play
    autoPlayEnabled: Boolean,
    onToggleAutoPlay: (Boolean) -> Unit,

    // subtitles
    onSubtitlesClick: () -> Unit,
    onSubtitlesLongClick: () -> Unit,

    // audio
    onAudioClick: () -> Unit,
    onAudioLongClick: () -> Unit,

    // video
    onQualityClick: () -> Unit,
    isEpisodeOnline: Boolean?,

    // more
    onMoreClick: () -> Unit,
    onMoreLongClick: () -> Unit,

    // cast
    castState: CastManager.CastState,
    onCastClick: () -> Unit,
    isCastEnabled: () -> Boolean,

    modifier: Modifier = Modifier,
    buttonSize: Dp = DS.Size.playerControlButton,
    isPortrait: Boolean = false,
    compactPortraitControls: Boolean = true,
    showDecoderButton: Boolean = true,
    showAutoPlayButton: Boolean = true,
    decoderTitle: String? = null,
    onDecoderClick: () -> Unit = {},
) {
    val isCompactPortrait = isPortrait && compactPortraitControls

    ControlsGroup(
        modifier = modifier,
        horizontalSpacing = if (isCompactPortrait) DS.Spacing.xxs else DS.Spacing.xs,
    ) {
        if (!isCompactPortrait && showDecoderButton && !decoderTitle.isNullOrBlank()) {
            ControlsButton(
                text = decoderTitle,
                onClick = onDecoderClick,
                onLongClick = onMoreClick,
                buttonHeight = buttonSize,
            )
        }
        if (!isCompactPortrait && showAutoPlayButton) {
            ControlsSurface(
                modifier = Modifier.height(buttonSize),
                shape = RoundedCornerShape(50),
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = DS.Spacing.sm),
                    contentAlignment = Alignment.Center,
                ) {
                    AutoPlaySwitch(
                        isChecked = autoPlayEnabled,
                        onToggleAutoPlay = onToggleAutoPlay,
                    )
                }
            }
        }
        if (isCastEnabled() || castState != CastManager.CastState.DISCONNECTED) {
            CastButton(
                castState = castState,
                onClick = onCastClick,
            )
        }
        ControlsButton(
            icon = Icons.Default.Audiotrack,
            title = "Audio",
            onClick = onAudioClick,
            onLongClick = onAudioLongClick,
            buttonSize = buttonSize,
        )
        ControlsButton(
            icon = Icons.Default.Subtitles,
            title = "Subtitles",
            onClick = onSubtitlesClick,
            onLongClick = onSubtitlesLongClick,
            buttonSize = buttonSize,
        )
        if (!isCompactPortrait && isEpisodeOnline == true) {
            ControlsButton(
                icon = Icons.Default.HighQuality,
                title = "Quality",
                onClick = onQualityClick,
                onLongClick = onQualityClick,
                buttonSize = buttonSize,
            )
        }
        ControlsButton(
            icon = Icons.Rounded.MoreVert,
            title = "More options",
            onClick = onMoreClick,
            onLongClick = onMoreLongClick,
            buttonSize = buttonSize,
        )
    }
}
