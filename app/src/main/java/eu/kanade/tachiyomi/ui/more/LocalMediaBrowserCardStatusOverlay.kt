package eu.kanade.tachiyomi.ui.more

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Shared MPV Extended-inspired status marker for local-media grid previews. */
@Composable
internal fun LocalMediaBrowserCardStatusOverlay(
    selected: Boolean,
    isFolder: Boolean,
    modifier: Modifier = Modifier,
) {
    when (LocalMediaBrowserCardStatusPolicy.marker(selected, isFolder)) {
        LocalMediaBrowserCardStatusPolicy.Marker.SELECTED -> Box(modifier.fillMaxSize()) {
            Icon(
                imageVector = Icons.Outlined.CheckCircle,
                contentDescription = "Selected",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(26.dp)
                    .background(MaterialTheme.colorScheme.surface, CircleShape),
            )
        }
        LocalMediaBrowserCardStatusPolicy.Marker.FOLDER -> Box(modifier.fillMaxSize()) {
            Icon(
                imageVector = Icons.Outlined.FolderOpen,
                contentDescription = "Folder",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
            )
        }
        LocalMediaBrowserCardStatusPolicy.Marker.NONE -> Unit
    }
}
