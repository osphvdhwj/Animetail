package eu.kanade.tachiyomi.ui.more

import android.net.Uri
import org.junit.Assert.assertTrue
import org.junit.Test

class VisibleSelectionScopeEmptySearchTest {
    @Test fun unmatchedSearchReturnsNoSelectableItems() {
        val videos = listOf(LocalVideoItem(Uri.parse("content://media/a"), "Alpha", 0, 0, null, null, 1))
        assertTrue(LocalMediaBrowserUiPolicy.visibleVideoUris(videos, null, "missing").isEmpty())
    }
}
