package eu.kanade.tachiyomi.ui.more

import kotlin.test.Test
import kotlin.test.assertEquals

class LocalMediaBrowserFileMetadataTrimTest {
    @Test fun trimsLabels() {
        assertEquals(listOf("Video", "2 MB", "Today"), LocalMediaBrowserFileMetadataPolicy.labels(" Video ", " 2 MB ", " Today "))
    }
}