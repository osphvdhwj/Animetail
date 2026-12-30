package eu.kanade.tachiyomi.ui.player.controls.components

import androidx.annotation.FloatRange
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import eu.kanade.presentation.design.DS
import kotlin.math.abs

/**
 * Renders video-layer software dimming for negative brightness values and optional warm comfort tint
 * for Night Mode without obscuring foreground HUD controls.
 */
@Composable
fun BrightnessOverlay(
    @FloatRange(from = -0.75, to = 1.0) brightness: Float,
    nightMode: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val targetAlpha = if (brightness < 0f) abs(brightness).coerceIn(0f, 0.75f) else 0f
    val brightnessAlpha by animateFloatAsState(
        targetValue = targetAlpha,
        animationSpec = DS.Motion.fast(),
        label = "brightness_overlay_alpha",
    )
    if (brightnessAlpha > 0f || nightMode) {
        Canvas(
            modifier = modifier.fillMaxSize(),
        ) {
            if (brightnessAlpha > 0f) {
                drawRect(Color.Black.copy(alpha = brightnessAlpha))
            }
            if (nightMode) {
                drawRect(Color(0xFFFF9800).copy(alpha = 0.14f))
            }
        }
    }
}
