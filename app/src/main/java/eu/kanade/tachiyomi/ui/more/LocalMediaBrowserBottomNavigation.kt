package eu.kanade.tachiyomi.ui.more

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

/** Primary destinations for the local media area. */
@Composable
fun LocalMediaBrowserBottomNavigation(
    selectedPage: LocalVideoPage,
    onNavigate: (LocalVideoPage) -> Unit,
) {
    NavigationBar {
        NavigationBarItem(
            selected = selectedPage == LocalVideoPage.FOLDERS || selectedPage == LocalVideoPage.LIBRARY,
            onClick = { onNavigate(LocalVideoPage.FOLDERS) },
            icon = { Icon(Icons.Outlined.FolderOpen, contentDescription = null) },
            label = { Text("Home") },
        )
        NavigationBarItem(
            selected = selectedPage == LocalVideoPage.RECENT,
            onClick = { onNavigate(LocalVideoPage.RECENT) },
            icon = { Icon(Icons.Outlined.History, contentDescription = null) },
            label = { Text("Recents") },
        )
        NavigationBarItem(
            selected = selectedPage == LocalVideoPage.PLAYLISTS,
            onClick = { onNavigate(LocalVideoPage.PLAYLISTS) },
            icon = { Icon(Icons.Outlined.PlaylistPlay, contentDescription = null) },
            label = { Text("Playlists") },
        )
        NavigationBarItem(
            selected = selectedPage == LocalVideoPage.FILES,
            onClick = { onNavigate(LocalVideoPage.FILES) },
            icon = { Icon(Icons.Outlined.VideoFile, contentDescription = null) },
            label = { Text("Files") },
        )
    }
}
