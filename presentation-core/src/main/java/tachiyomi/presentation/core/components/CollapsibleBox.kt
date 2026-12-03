package tachiyomi.presentation.core.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.unit.dp
import tachiyomi.presentation.core.design.DS
import tachiyomi.presentation.core.theme.header

@Composable
fun CollapsibleBox(
    heading: String,
    // SY -->
    startExpanded: Boolean = false,
    // SY <--
    content: @Composable () -> Unit,
) {
    var expanded by remember { mutableStateOf(startExpanded) }
    val interactionSource = remember { MutableInteractionSource() }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = DS.Motion.pop(),
        label = "collapsible_chevron",
    )
    val chevronScale by animateFloatAsState(
        targetValue = if (expanded) 1.08f else 1f,
        animationSpec = DS.Motion.pop(),
        label = "collapsible_chevron_scale",
    )
    val headingColor by animateColorAsState(
        targetValue = if (expanded) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = DS.Motion.emphasized(),
        label = "collapsible_heading_color",
    )

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true),
                    onClick = { expanded = !expanded },
                )
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = heading,
                style = MaterialTheme.typography.header,
                color = headingColor,
            )

            Spacer(modifier = Modifier.weight(1f))

            Icon(
                imageVector = Icons.Default.ExpandMore,
                contentDescription = null,
                tint = headingColor,
                modifier = Modifier
                    .scale(chevronScale)
                    .rotate(chevronRotation),
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(
                expandFrom = Alignment.Top,
                animationSpec = DS.Motion.fold(),
            ) + slideInVertically(
                animationSpec = DS.Motion.fold(),
                initialOffsetY = { -it / 8 },
            ) + fadeIn(DS.Motion.emphasized()),
            exit = shrinkVertically(
                shrinkTowards = Alignment.Top,
                animationSpec = DS.Motion.fold(),
            ) + slideOutVertically(
                animationSpec = DS.Motion.fold(),
                targetOffsetY = { -it / 8 },
            ) + fadeOut(DS.Motion.fast()),
        ) {
            content()
        }

        HorizontalDivider()
    }
}
