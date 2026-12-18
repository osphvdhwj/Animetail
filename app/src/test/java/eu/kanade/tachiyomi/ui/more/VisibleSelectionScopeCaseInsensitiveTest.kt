package eu.kanade.tachiyomi.ui.more

import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Test

class VisibleSelectionScopeCaseInsensitiveTest {
    @Test fun searchIsCaseInsensitive() {
        val videos = listOf(video("a", "HOLIDAY"))
        assertEquals(listOf("content://media/a"), LocalMediaBrowserUiPolicy.visibleVideoUris(videos, null, "holiday"))
    }
    private fun video(id: String, title: String) = LocalVideoItem(Uri.parse("content://media/$id"), title, 0, 0, null, null, 1)
}
