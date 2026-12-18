package eu.kanade.tachiyomi.ui.more

import kotlin.test.Test
import kotlin.test.assertEquals

class LocalMediaBrowserFileMetadataBlankDateTest {
    @Test fun omitsBlankDate() {
        assertEquals(listOf("Video", "1 MB"), LocalMediaBrowserFileMetadataPolicy.labels("Video", "1 MB", " "))
    }
}