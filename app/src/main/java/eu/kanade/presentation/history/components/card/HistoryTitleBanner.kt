package eu.kanade.presentation.history.components.card

import eu.kanade.presentation.design.DS

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import eu.kanade.domain.history.HistoryBannerArt
import eu.kanade.presentation.history.components.HistoryArtwork
import eu.kanade.presentation.history.components.isArtworkBlurSupported
import tachiyomi.presentation.core.design.LocalIosMode

/** Flat card surface for history title cards. iOS Mode uses a neutral dark surface. */
@Composable
internal fun historyCardSurfaceColor(): Color {
    val scheme = MaterialTheme.colorScheme
    return if (LocalIosMode.current.enabled && scheme.background.luminance() < 0.5f) {
        Color(0xFF16161A)
    } else {
        scheme.surfaceContainerLow
    }
}

/** Artwork strip at the top of a title card, darkened slightly and fading into the card color. */
@Composable
fun HistoryTitleBanner(
    art: HistoryBannerArt,
    modifier: Modifier = Modifier,
) {
    val cardColor = historyCardSurfaceColor()
    if (LocalIosMode.current.enabled) {
        // iOS Mode: no blurred artwork smear behind the title, just a flat neutral card surface.
        Box(modifier.background(cardColor))
        return
    }
    // A cover can't be blurred before Android 12, so it gets a stronger wash to hide the upscaling.
    val coverWash = art is HistoryBannerArt.BlurredCover && !isArtworkBlurSupported
    val shade = remember(cardColor, coverWash) {
        Brush.verticalGradient(
            0f to Color.Black.copy(alpha = 0.25f),
            0.5f to cardColor.copy(alpha = if (coverWash) 0.6f else 0.2f),
            1f to cardColor,
        )
    }
    Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
        HistoryArtwork(art = art, coverBlur = DS.Spacing.sm)
        Box(Modifier.fillMaxSize().background(shade))
    }
}
