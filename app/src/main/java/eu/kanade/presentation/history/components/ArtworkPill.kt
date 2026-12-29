package eu.kanade.presentation.history.components

import eu.kanade.presentation.design.DS

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Short label over a corner of some artwork. */
@Composable
fun ArtworkPill(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier
            .clip(DS.radiusSmall)
            .background(Color.Black.copy(alpha = 0.45f))
            .padding(horizontal = DS.Spacing.sm, vertical = 3.dp),
        color = Color.White,
        style = MaterialTheme.typography.labelSmall,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
