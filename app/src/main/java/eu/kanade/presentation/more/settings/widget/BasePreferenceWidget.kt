package eu.kanade.presentation.more.settings.widget

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.StartOffsetType
import androidx.compose.animation.core.repeatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.presentation.design.DS
import eu.kanade.presentation.more.settings.LocalPreferenceGroupPosition
import eu.kanade.presentation.more.settings.LocalPreferenceHighlighted
import eu.kanade.presentation.more.settings.LocalPreferenceMinHeight
import eu.kanade.presentation.more.settings.PreferencePosition
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

private val GroupFirstShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
private val GroupLastShape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)

@Composable
internal fun Modifier.preferenceCardContainer(
    position: PreferencePosition = LocalPreferenceGroupPosition.current,
): Modifier {
    val shape = when (position) {
        PreferencePosition.Standalone, PreferencePosition.Single -> DS.radiusCard
        PreferencePosition.First -> GroupFirstShape
        PreferencePosition.Middle -> RectangleShape
        PreferencePosition.Last -> GroupLastShape
    }
    val verticalOuter = when (position) {
        PreferencePosition.Standalone, PreferencePosition.Single -> 4.dp
        else -> 0.dp
    }
    return this
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = verticalOuter)
        .clip(shape)
        .background(DS.Glass.containerColor(0.80f), shape)
        .border(DS.strokeHairline, DS.Glass.borderColor(0.22f), shape)
}

@Composable
internal fun BasePreferenceWidget(
    modifier: Modifier = Modifier,
    title: String? = null,
    subcomponent: @Composable (ColumnScope.() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    widget: @Composable (() -> Unit)? = null,
) {
    val highlighted = LocalPreferenceHighlighted.current
    val minHeight = LocalPreferenceMinHeight.current
    val position = LocalPreferenceGroupPosition.current
    val showBottomDivider = position == PreferencePosition.First || position == PreferencePosition.Middle

    Column(
        modifier = modifier.preferenceCardContainer(position),
    ) {
        Row(
            modifier = Modifier
                .highlightBackground(highlighted)
                .sizeIn(minHeight = minHeight)
                .clickable(enabled = onClick != null, onClick = { onClick?.invoke() })
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Box(
                    modifier = Modifier.padding(start = PrefsHorizontalPadding, end = 8.dp),
                    content = { icon() },
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = PrefsVerticalPadding),
            ) {
                if (!title.isNullOrBlank()) {
                    Text(
                        modifier = Modifier.padding(horizontal = PrefsHorizontalPadding),
                        text = title,
                        overflow = TextOverflow.Ellipsis,
                        maxLines = 2,
                        style = MaterialTheme.typography.titleLarge,
                        fontSize = TitleFontSize,
                    )
                }
                subcomponent?.invoke(this)
            }
            if (widget != null) {
                Box(
                    modifier = Modifier.padding(end = PrefsHorizontalPadding),
                    content = { widget() },
                )
            }
        }
        if (showBottomDivider) {
            HorizontalDivider(
                thickness = DS.strokeHairline,
                color = DS.Glass.borderColor(0.20f),
                modifier = Modifier.padding(horizontal = PrefsHorizontalPadding),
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

internal val TrailingWidgetBuffer = 16.dp
internal val PrefsHorizontalPadding = 16.dp
internal val PrefsVerticalPadding = 16.dp
internal val TitleFontSize = 16.sp
