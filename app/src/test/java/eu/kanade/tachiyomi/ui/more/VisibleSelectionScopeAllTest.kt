package eu.kanade.tachiyomi.ui.more

import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Test

class VisibleSelectionScopeAllTest {
    @Test fun noFolderAndEmptyQueryIncludesEveryVideo() {
        val videos = listOf(video("a", "Alpha"), video("b", "Beta"))
        assertEquals(listOf("content://media/a", "content://media/b"), LocalMediaBrowserUiPolicy.visibleVideoUris(videos, null, ""))
    }
    private fun video(id: String, title: String) = LocalVideoItem(Uri.parse("content://media/$id"), title, 0, 0, null, null, 1)
}
