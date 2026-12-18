package eu.kanade.tachiyomi.ui.more

import kotlin.test.Test
import kotlin.test.assertEquals

class LocalMediaBrowserFileMetadataOrderTest {
    @Test fun keepsTypeSizeAndDateOrder() {
        assertEquals(listOf("MP4", "1.2 GB", "18 Dec 2026"), LocalMediaBrowserFileMetadataPolicy.labels("MP4", "1.2 GB", "18 Dec 2026"))
    }
}