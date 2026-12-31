package eu.kanade.presentation.history.components

import eu.kanade.presentation.design.DS

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.util.system.IosCapability
import mihon.app.di.appGraph
import tachiyomi.presentation.core.design.IosCapabilityTier
import tachiyomi.presentation.core.design.LocalIosMode
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.i18n.stringResource
import tachiyomi.presentation.core.util.collectAsState
import tachiyomi.presentation.core.util.collectAsState
import androidx.compose.ui.platform.LocalContext

private val DefaultPosterShape = DS.radiusMedium

/** Cover lifted above the artwork it overlaps. */
@Composable
fun HistoryPoster(
    cover: Any,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    onClick: (() -> Unit)? = null,
    shape: Shape = DefaultPosterShape,
    isAdult: Boolean = false,
) {
    val context = LocalContext.current
    val blurAdultCovers by remember { context.appGraph.uiPreferences.historyBlurAdultCovers }.collectAsState()
    val shouldBlur = isAdult && blurAdultCovers
    var revealed by remember(cover) { mutableStateOf(false) }
    val blurred = shouldBlur && !revealed
    val iosMode = LocalIosMode.current
    val blurFallback = iosMode.tier != IosCapabilityTier.TIER_2 ||
        !iosMode.systemMotionAllowed ||
        IosCapability.isBatterySaverOn(context)
    val liveBlur = blurred && !blurFallback
    val coverStateLabel = stringResource(
        if (blurred) MR.strings.history_cover_hidden else MR.strings.history_cover_shown,
    )
    val revealLabel = stringResource(MR.strings.history_reveal_cover)
    val hideLabel = stringResource(MR.strings.history_hide_cover)

    Box(
        modifier = modifier
            .shadow(6.dp, shape)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .semantics(mergeDescendants = true) {
                if (shouldBlur) {
                    this.contentDescription = coverStateLabel
                    stateDescription = coverStateLabel
                    liveRegion = LiveRegionMode.Polite
                    customActions = buildList {
                        if (blurred) {
                            add(CustomAccessibilityAction(revealLabel) { revealed = true; true })
                        } else {
                            add(CustomAccessibilityAction(hideLabel) { revealed = false; true })
                        }
                    }
                } else {
                    this.contentDescription = contentDescription
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            model = cover,
            contentDescription = if (blurred) null else contentDescription,
            contentScale = ContentScale.Crop,
            error = painterResource(R.drawable.cover_error_vector),
            modifier = Modifier
                .fillMaxSize()
                .blur(if (liveBlur) 12.dp else 0.dp),
        )
        if (blurred) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        MaterialTheme.colorScheme.scrim.copy(
                            alpha = if (blurFallback) 0.85f else 0.35f,
                        ),
                    )
                    .clickable(
                        onClickLabel = stringResource(MR.strings.history_reveal_cover),
                        onClick = { revealed = true },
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
