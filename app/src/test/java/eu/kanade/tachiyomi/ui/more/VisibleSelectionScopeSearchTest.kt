package eu.kanade.tachiyomi.ui.more

import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Test

class VisibleSelectionScopeSearchTest {
    @Test fun filtersVisibleItemsByTitle() {
        val videos = listOf(video("a", "Holiday"), video("b", "Lecture"))
        assertEquals(listOf("content://media/a"), LocalMediaBrowserUiPolicy.visibleVideoUris(videos, null, "hol"))
    }
    private fun video(id: String, title: String) = LocalVideoItem(Uri.parse("content://media/$id"), title, 0, 0, null, null, 1)
}
