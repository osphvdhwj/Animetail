package tachiyomi.presentation.core.components.material

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import tachiyomi.presentation.core.design.DS
import tachiyomi.presentation.core.components.Pill

@Composable
fun TabText(
    text: String,
    badgeCount: Int? = null,
) {
    val pillAlpha = if (isSystemInDarkTheme()) DS.Opacity.badgeDark else DS.Opacity.badgeLight

    Row(
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (badgeCount != null) {
            Pill(
                text = "$badgeCount",
                modifier = Modifier.padding(start = DS.Spacing.compact),
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = pillAlpha),
                fontSize = DS.TypeScale.badge,
            )
        }
    }
}
