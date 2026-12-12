package eu.kanade.presentation.entries.anime.components

import eu.kanade.presentation.design.DS

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import eu.kanade.presentation.design.bouncyPress
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

@Composable
fun OutlinedButtonWithArrow(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.AutoMirrored.Filled.ArrowForward,
) {
    val interactionSource = remember { MutableInteractionSource() }
    OutlinedButton(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier.bouncyPress(interactionSource = interactionSource)
            .fillMaxWidth()
            .padding(
                horizontal = DS.Spacing.lg,
                vertical = DS.Spacing.sm,
            ),
        colors = ButtonDefaults.outlinedButtonColors(),
        shape = DS.radiusSmall,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = text,
            )
            Spacer(modifier = Modifier.width(DS.Spacing.xs))
            Icon(
                imageVector = icon,
                contentDescription = "Arrow",
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun OutlinedButtonWithArrowPreview() {
    OutlinedButtonWithArrow(
        text = "Click Me",
        onClick = { /* Do nothing */ },
    )
}
