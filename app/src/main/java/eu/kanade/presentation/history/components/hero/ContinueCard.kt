package eu.kanade.presentation.history.components.hero

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import eu.kanade.tachiyomi.util.system.IosCapability
import tachiyomi.presentation.core.design.IosCapabilityTier
import tachiyomi.presentation.core.design.LocalIosMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import eu.kanade.domain.history.ContinueCardShape
import eu.kanade.domain.history.HistoryEntry
import eu.kanade.domain.history.HistoryMedia
import eu.kanade.presentation.history.components.progressText
import eu.kanade.presentation.history.components.supportingLine
import eu.kanade.presentation.history.continueActionLabel
import eu.kanade.presentation.history.numberLabel
import mihon.app.di.appGraph
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState

// Covers the lower half, where the text sits; it stays fairly dark higher up for a tall title on a short card.
private val InfoShade = Brush.verticalGradient(
    0f to Color.Transparent,
    0.5f to Color.Black.copy(alpha = 0.15f),
    0.72f to Color.Black.copy(alpha = 0.6f),
    1f to Color.Black.copy(alpha = 0.85f),
)

/**
 * One unfinished title with its title, position and resume button: a large sharp cover with the info over it, or in
 * a [ContinueCardShape.Wide] card the cover beside the info. [onClick] resumes the centered card and brings a neighbor
 * to the center.
 */
@Composable
fun ContinueCard(
    entry: HistoryEntry,
    media: HistoryMedia,
    shape: ContinueCardShape,
    isCentered: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val position = supportingLine(media.numberLabel(entry), media.progressText(entry))
    val resumeLabel = media.continueActionLabel()
    val description = listOf(entry.title, position, entry.sourceName).filter(String::isNotEmpty).joinToString()
    val context = LocalContext.current
    val blurAdultCovers by remember { context.appGraph.uiPreferences.historyBlurAdultCovers }.collectAsState()
    // Keyed by history id so a pager page reused for another entry starts blurred again.
    var revealed by remember(entry.historyId) { mutableStateOf(false) }
    val blurEnabled = entry.isNsfwSource && blurAdultCovers
    val blurred = blurEnabled && !revealed
    val iosMode = LocalIosMode.current
    val blurFallback = iosMode.tier != IosCapabilityTier.TIER_2 ||
        !iosMode.systemMotionAllowed ||
        IosCapability.isBatterySaverOn(context)
    val liveBlur = blurred && !blurFallback
    val revealLabel = stringResource(MR.strings.history_reveal_cover)
    val hideLabel = stringResource(MR.strings.history_hide_cover)
    val coverStateLabel = stringResource(
        if (blurred) MR.strings.history_cover_hidden else MR.strings.history_cover_shown,
    )
    val tapLabel = when {
        blurred -> revealLabel
        isCentered -> resumeLabel
        else -> null
    }
    val displayResumeLabel = if (blurred) revealLabel else resumeLabel
    val cardClick = {
        if (blurred) revealed = true else onClick()
    }
    val frame = modifier
        .fillMaxWidth()
        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        .combinedClickable(
            onClickLabel = tapLabel,
            onClick = cardClick,
            onLongClickLabel = stringResource(MR.strings.action_menu),
            onLongClick = onLongClick,
        )
        .semantics(mergeDescendants = true) {
            contentDescription = if (blurred) coverStateLabel else description
            if (blurEnabled) {
                stateDescription = coverStateLabel
                liveRegion = LiveRegionMode.Polite
                customActions = buildList {
                    if (blurred) {
                        add(CustomAccessibilityAction(revealLabel) { revealed = true; true })
                    } else {
                        add(CustomAccessibilityAction(hideLabel) { revealed = false; true })
                    }
                }
            }
        }
    when (shape) {
        ContinueCardShape.Poster -> Box(frame) {
            AsyncImage(
                model = entry.coverData,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(if (liveBlur) 12.dp else 0.dp),
            )
            Box(Modifier.fillMaxSize().background(InfoShade))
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
            ContinueCardInfo(
                title = entry.title,
                position = position,
                progress = entry.progress?.fraction,
                resumeLabel = displayResumeLabel,
                onResume = cardClick,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }

        ContinueCardShape.Wide -> ContinueCardWide(
            entry = entry,
            position = position,
            resumeLabel = displayResumeLabel,
            onResume = cardClick,
            blurred = blurred,
            modifier = frame,
        )
    }
}
