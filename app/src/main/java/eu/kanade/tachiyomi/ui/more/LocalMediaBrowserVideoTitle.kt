package eu.kanade.tachiyomi.ui.more

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow

/** MPV Extended-inspired title emphasis for entries present in playback history. */
@Composable
internal fun LocalMediaBrowserVideoTitle(
    title: String,
    recentlyPlayed: Boolean,
    style: TextStyle,
    maxLines: Int,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        style = if (recentlyPlayed) style.copy(fontStyle = FontStyle.Italic) else style,
        color = if (recentlyPlayed) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}
