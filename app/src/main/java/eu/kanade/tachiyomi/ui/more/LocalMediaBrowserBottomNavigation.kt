package eu.kanade.tachiyomi.ui.more

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen as FilledFolderOpen
import androidx.compose.material.icons.filled.History as FilledHistory
import androidx.compose.material.icons.filled.PlaylistPlay as FilledPlaylistPlay
import androidx.compose.material.icons.filled.VideoFile as FilledVideoFile
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

/** Primary destinations for the local media area. */
@Composable
internal fun LocalMediaBrowserBottomNavigation(
    selectedPage: LocalVideoPage,
    onNavigate: (LocalVideoPage) -> Unit,
) {
    NavigationBar(
        modifier = Modifier.clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)),
    ) {
        NavigationBarItem(
            selected = selectedPage == LocalVideoPage.FOLDERS || selectedPage == LocalVideoPage.LIBRARY,
            onClick = { onNavigate(LocalVideoPage.FOLDERS) },
            icon = {
                Icon(
                    if (selectedPage == LocalVideoPage.FOLDERS || selectedPage == LocalVideoPage.LIBRARY) FilledFolderOpen else Icons.Outlined.FolderOpen,
                    contentDescription = null,
                )
            },
            label = { Text("Home") },
        )
        NavigationBarItem(
            selected = selectedPage == LocalVideoPage.RECENT,
            onClick = { onNavigate(LocalVideoPage.RECENT) },
            icon = {
                Icon(
                    if (selectedPage == LocalVideoPage.RECENT) FilledHistory else Icons.Outlined.History,
                    contentDescription = null,
                )
            },
            label = { Text("Recents") },
        )
        NavigationBarItem(
            selected = selectedPage == LocalVideoPage.PLAYLISTS,
            onClick = { onNavigate(LocalVideoPage.PLAYLISTS) },
            icon = {
                Icon(
                    if (selectedPage == LocalVideoPage.PLAYLISTS) FilledPlaylistPlay else Icons.Outlined.PlaylistPlay,
                    contentDescription = null,
                )
            },
            label = { Text("Playlists") },
        )
        NavigationBarItem(
            selected = selectedPage == LocalVideoPage.FILES,
            onClick = { onNavigate(LocalVideoPage.FILES) },
            icon = {
                Icon(
                    if (selectedPage == LocalVideoPage.FILES) FilledVideoFile else Icons.Outlined.VideoFile,
                    contentDescription = null,
                )
            },
            label = { Text("Files") },
        )
    }
}
