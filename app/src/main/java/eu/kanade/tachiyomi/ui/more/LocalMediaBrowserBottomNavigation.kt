package eu.kanade.tachiyomi.ui.more


import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.ui.graphics.Color
import eu.kanade.presentation.design.appearanceSurface
import tachiyomi.presentation.core.design.AppearanceSurfaceCategory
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
        modifier = Modifier.appearanceSurface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            borderWidth = 0.dp,
            category = AppearanceSurfaceCategory.NAVIGATION,
        ),
        containerColor = Color.Transparent,
    ) {
        NavigationBarItem(
            selected = selectedPage == LocalVideoPage.FOLDERS || selectedPage == LocalVideoPage.LIBRARY,
            onClick = { onNavigate(LocalVideoPage.FOLDERS) },
            icon = {
                Icon(
                    if (selectedPage == LocalVideoPage.FOLDERS || selectedPage == LocalVideoPage.LIBRARY) Icons.Filled.FolderOpen else Icons.Outlined.FolderOpen,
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
                    if (selectedPage == LocalVideoPage.RECENT) Icons.Filled.History else Icons.Outlined.History,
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
                    if (selectedPage == LocalVideoPage.PLAYLISTS) Icons.Filled.PlaylistPlay else Icons.Outlined.PlaylistPlay,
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
                    if (selectedPage == LocalVideoPage.FILES) Icons.Filled.VideoFile else Icons.Outlined.VideoFile,
                    contentDescription = null,
                )
            },
            label = { Text("Files") },
        )
    }
}
