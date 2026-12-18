package eu.kanade.tachiyomi.ui.more

import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Test

class VisibleSelectionScopeFolderTest {
    @Test fun limitsItemsToActiveFolder() {
        val videos = listOf(video("a", "Alpha", "Camera"), video("b", "Beta", "Downloads"))
        assertEquals(listOf("content://media/a"), LocalMediaBrowserUiPolicy.visibleVideoUris(videos, "Camera", ""))
    }
    private fun video(id: String, title: String, folder: String) = LocalVideoItem(Uri.parse("content://media/$id"), title, 0, 0, null, folder, 1)
}
