package eu.kanade.presentation.more.settings.widget

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.StartOffsetType
import androidx.compose.animation.core.repeatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.design.bouncyClickable
import tachiyomi.presentation.core.components.material.DISABLED_ALPHA
import eu.kanade.presentation.more.settings.LocalPreferenceGroupPosition
import eu.kanade.presentation.more.settings.LocalPreferenceHighlighted
import eu.kanade.presentation.more.settings.LocalPreferenceMinHeight
import eu.kanade.presentation.more.settings.PreferencePosition
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

@Composable
internal fun Modifier.preferenceCardContainer(
    @Suppress("UNUSED_PARAMETER") position: PreferencePosition = LocalPreferenceGroupPosition.current,
): Modifier = this.fillMaxWidth()

@Composable
internal fun BasePreferenceWidget(
    modifier: Modifier = Modifier,
    title: String? = null,
    subcomponent: @Composable (ColumnScope.() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    widget: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
) {
    val contentAlpha = if (enabled) 1f else DISABLED_ALPHA
    val highlighted = LocalPreferenceHighlighted.current
    val minHeight = LocalPreferenceMinHeight.current
    val groupPosition = LocalPreferenceGroupPosition.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .highlightBackground(highlighted)
                .sizeIn(minHeight = minHeight)
                .then(
                    if (onClick != null) {
                        Modifier.bouncyClickable(
                            pressedScale = 0.97f,
                            shape = DS.radiusSmall,
                            onClick = onClick,
                        )
                    } else {
                        Modifier
                    },
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Box(
                    modifier = Modifier.padding(start = PrefsHorizontalPadding, end = DS.Spacing.sm),
                    content = { icon() },
                )
            }
            Column(
                modifier = Modifier.weight(1f).padding(vertical = PrefsVerticalPadding),
            ) {
                if (!title.isNullOrBlank()) {
                    Text(
                        modifier = Modifier.padding(horizontal = PrefsHorizontalPadding),
                        text = title,
                        overflow = TextOverflow.Ellipsis,
                        maxLines = 2,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium),
                    )
                }
                subcomponent?.invoke(this)
            }
            if (widget != null) {
                Box(modifier = Modifier.padding(end = PrefsHorizontalPadding), content = { widget() })
            }
        }
        if (groupPosition != PreferencePosition.Last && groupPosition != PreferencePosition.Single) {
            HorizontalDivider(
                thickness = DS.strokeHairline,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
            )
        }
    }
}

internal fun Modifier.highlightBackground(highlighted: Boolean): Modifier = composed {
    var highlightFlag by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (highlighted) {
            highlightFlag = true
            delay(3.seconds)
            highlightFlag = false
        }
    }
    val highlight by animateColorAsState(
        targetValue = if (highlightFlag) {
            MaterialTheme.colorScheme.surfaceTint.copy(alpha = .12f)
        } else {
            Color.Transparent
        },
        animationSpec = if (highlightFlag) {
            repeatable(
                iterations = 5,
                animation = DS.Motion.fast(),
                repeatMode = RepeatMode.Reverse,
                initialStartOffset = StartOffset(
                    offsetMillis = 600,
                    offsetType = StartOffsetType.Delay,
                ),
            )
        } else {
            DS.Motion.fast()
        },
        label = "highlight",
    )
    Modifier.background(color = highlight)
}

internal val TrailingWidgetBuffer = DS.Spacing.lg
internal val PrefsHorizontalPadding = DS.Spacing.settingsItemHorizontal
internal val PrefsVerticalPadding = DS.Spacing.settingsItemVertical
