package eu.kanade.tachiyomi.ui.more

import kotlin.test.Test
import kotlin.test.assertEquals

class LocalMediaBrowserFileMetadataBlankTypeTest {
    @Test fun omitsBlankType() {
        assertEquals(listOf("1 MB"), LocalMediaBrowserFileMetadataPolicy.labels(" ", "1 MB", null))
    }
}