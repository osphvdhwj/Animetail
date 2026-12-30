package eu.kanade.presentation.history.components

import eu.kanade.presentation.design.DS

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import tachiyomi.presentation.core.design.iosAnimatedProgress

@Composable
fun HistoryProgressBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    trackColor: Color = Color.Black.copy(alpha = 0.35f),
) {
    val animatedFraction = iosAnimatedProgress(fraction)
    LinearProgressIndicator(
        progress = { animatedFraction },
        modifier = modifier
            .fillMaxWidth()
            .height(3.dp),
        color = MaterialTheme.colorScheme.primary,
        trackColor = trackColor,
        gapSize = DS.Spacing.none,
        drawStopIndicator = {},
    )
}
