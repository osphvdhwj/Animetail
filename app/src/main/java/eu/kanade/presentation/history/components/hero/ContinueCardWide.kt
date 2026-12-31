package eu.kanade.presentation.history.components.hero

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import eu.kanade.domain.history.HistoryEntry
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import eu.kanade.tachiyomi.util.system.IosCapability
import tachiyomi.presentation.core.design.IosCapabilityTier
import tachiyomi.presentation.core.design.LocalIosMode

// The cover fills the card behind the info too, dark enough for the light text on any art.
private val BehindInfoDim = Color.Black.copy(alpha = 0.62f)

/** Landscape [ContinueCard]: the sharp cover on the left and the info beside it, over the same cover dimmed. */
@Composable
internal fun ContinueCardWide(
    entry: HistoryEntry,
    position: String,
    resumeLabel: String,
    onResume: () -> Unit,
    blurred: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val iosMode = LocalIosMode.current
    val blurFallback = iosMode.tier != IosCapabilityTier.TIER_2 ||
        !iosMode.systemMotionAllowed ||
        IosCapability.isBatterySaverOn(context)
    val coverBlur = if (blurred && !blurFallback) 12.dp else 0.dp
    Box(modifier) {
        AsyncImage(
            model = entry.coverData,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .blur(coverBlur),
        )
        Box(Modifier.fillMaxSize().background(BehindInfoDim))
        Row(Modifier.fillMaxSize()) {
            AsyncImage(
                model = entry.coverData,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxHeight()
                    .aspectRatio(2f / 3f)
                    .blur(coverBlur),
            )
            ContinueCardInfo(
                title = entry.title,
                position = position,
                progress = entry.progress?.fraction,
                resumeLabel = resumeLabel,
                onResume = onResume,
                titleMaxLines = 1,
                modifier = Modifier.weight(1f).align(Alignment.Bottom),
            )
        }
        if (blurred) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        MaterialTheme.colorScheme.scrim.copy(
                            alpha = if (blurFallback) 0.85f else 0f,
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Visibility,
                    contentDescription = stringResource(MR.strings.history_reveal_cover),
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}
