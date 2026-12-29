package eu.kanade.tachiyomi.ui.player.controls.components

import eu.kanade.presentation.design.DS
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import tachiyomi.presentation.core.components.material.Surface
import eu.kanade.presentation.design.playerFrostedGlass
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Horizontal slide-to-unlock pill shown when player controls are locked.
 */
@Composable
fun SlideToUnlock(
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val hapticFeedback = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val trackWidth = 200.dp
    val trackHeight = 64.dp
    val thumbSize = 56.dp
    val thumbPadding = DS.Spacing.xs

    val maxDragPx = with(density) { (trackWidth - thumbSize - thumbPadding * 2).toPx() }
    val dragOffset = remember { Animatable(0f) }
    var isUnlocked by remember { mutableStateOf(false) }

    val progress = (dragOffset.value / maxDragPx).coerceIn(0f, 1f)
    val textAlpha = (1f - progress * 2f).coerceIn(0f, 1f)

    fun unlock() {
        if (isUnlocked) return
        isUnlocked = true
        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
        onUnlock()
    }

    Surface(
        modifier = modifier
            .width(trackWidth)
            .height(trackHeight)
            .playerFrostedGlass(shape = DS.radiusPill, alpha = 0.80f)
            .clickable(
                onClickLabel = "Unlock player controls",
                onClick = ::unlock,
            ),
        shape = DS.radiusPill,
        color = Color.Transparent,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(thumbPadding),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = "Tap or slide to unlock",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(start = DS.Spacing.xxl)
                    .alpha(textAlpha),
            )

            Surface(
                modifier = Modifier
                    .offset { IntOffset(dragOffset.value.roundToInt(), 0) }
                    .size(thumbSize)
                    .draggable(
                        orientation = Orientation.Horizontal,
                        state = rememberDraggableState { delta ->
                            if (!isUnlocked) {
                                val next = (dragOffset.value + delta).coerceIn(0f, maxDragPx)
                                scope.launch { dragOffset.snapTo(next) }
                            }
                        },
                        onDragStopped = {
                            if (progress >= 0.55f) {
                                unlock()
                                scope.launch { dragOffset.animateTo(maxDragPx, spring()) }
                            } else {
                                scope.launch {
                                    dragOffset.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = 400f))
                                }
                            }
                        },
                    ),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = DS.Spacing.xs,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Crossfade(
                        targetState = progress >= 0.85f || isUnlocked,
                        label = "lock_icon_fade",
                    ) { unlocked ->
                        Icon(
                            imageVector = if (unlocked) Icons.Filled.LockOpen else Icons.Filled.Lock,
                            contentDescription = "Slide to Unlock",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(DS.Spacing.xxl),
                        )
                    }
                }
            }
        }
    }
}
