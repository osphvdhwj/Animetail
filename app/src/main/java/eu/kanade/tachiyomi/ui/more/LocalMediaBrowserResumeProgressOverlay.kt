package eu.kanade.tachiyomi.ui.more

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.ui.player.settings.PlayerPreferences

/** MPV Extended-style playback progress strip anchored to a video thumbnail's lower edge. */
@Composable
internal fun LocalMediaBrowserResumeProgressOverlay(
    video: LocalVideoItem,
    preferences: PlayerPreferences,
    modifier: Modifier = Modifier,
) {
    val encodedUri = Uri.encode(video.uri.toString())
    val position = LocalVideoResumePolicy.read(preferences.localVideoResumePositions().get(), encodedUri)
    val progress = LocalVideoResumeProgressPolicy.fraction(position, video.durationMs) ?: return
    Box(
        modifier = modifier.fillMaxWidth().height(4.dp)
            .background(Color.Black.copy(alpha = 0.58f)),
    ) {
        Box(
            modifier = Modifier.fillMaxHeight()
                .fillMaxWidth(progress)
                .background(androidx.compose.material3.MaterialTheme.colorScheme.primary),
        )
    }
}
