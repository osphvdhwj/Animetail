package eu.kanade.tachiyomi.ui.player.controls

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.design.playerFrostedGlass
import eu.kanade.tachiyomi.ui.player.CastManager
import eu.kanade.tachiyomi.ui.player.cast.components.CastButton
import eu.kanade.tachiyomi.ui.player.controls.components.AutoPlaySwitch
import eu.kanade.tachiyomi.ui.player.controls.components.ControlsButton
import tachiyomi.presentation.core.components.material.padding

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
) {
    Row(
        modifier = modifier
            .playerFrostedGlass(shape = DS.radiusPill, alpha = 0.50f)
            .padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        AutoPlaySwitch(
            isChecked = autoPlayEnabled,
            onToggleAutoPlay = onToggleAutoPlay,
            modifier = Modifier
                .padding(vertical = MaterialTheme.padding.small, horizontal = MaterialTheme.padding.small)
                .size(width = 46.dp, height = 24.dp),
        )
        if (isCastEnabled()) {
            CastButton(
                castState = castState,
                onClick = onCastClick,
                modifier = Modifier.padding(horizontal = MaterialTheme.padding.small),
            )
        }
        ControlsButton(
            icon = Icons.Default.Subtitles,
            onClick = onSubtitlesClick,
            onLongClick = onSubtitlesLongClick,
            horizontalSpacing = MaterialTheme.padding.small,
        )
        ControlsButton(
            icon = Icons.Default.Audiotrack,
            onClick = onAudioClick,
            onLongClick = onAudioLongClick,
            horizontalSpacing = MaterialTheme.padding.small,
        )
        if (isEpisodeOnline == true) {
            ControlsButton(
                icon = Icons.Default.HighQuality,
                onClick = onQualityClick,
                onLongClick = onQualityClick,
                horizontalSpacing = MaterialTheme.padding.small,
            )
        }
        ControlsButton(
            icon = Icons.Default.MoreVert,
            onClick = onMoreClick,
            onLongClick = onMoreLongClick,
            horizontalSpacing = MaterialTheme.padding.small,
        )
    }
}
