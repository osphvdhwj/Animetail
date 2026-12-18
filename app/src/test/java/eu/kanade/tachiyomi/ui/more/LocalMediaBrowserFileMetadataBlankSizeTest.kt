package eu.kanade.tachiyomi.ui.more

import kotlin.test.Test
import kotlin.test.assertEquals

class LocalMediaBrowserFileMetadataBlankSizeTest {
    @Test fun omitsBlankSize() {
        assertEquals(listOf("Video", "Today"), LocalMediaBrowserFileMetadataPolicy.labels("Video", "  ", "Today"))
    }
}