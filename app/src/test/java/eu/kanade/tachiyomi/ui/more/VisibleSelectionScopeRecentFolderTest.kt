package eu.kanade.tachiyomi.ui.more

import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Test

class VisibleSelectionScopeRecentFolderTest {
    @Test fun recentShortcutDoesNotConstrainByFolderName() {
        val videos = listOf(video("a", "Alpha", "Camera"), video("b", "Beta", "Downloads"))
        assertEquals(2, LocalMediaBrowserUiPolicy.visibleVideoUris(videos, RECENT_FOLDER_FILTER, "").size)
    }
    private fun video(id: String, title: String, folder: String) = LocalVideoItem(Uri.parse("content://media/$id"), title, 0, 0, null, folder, 1)
}
