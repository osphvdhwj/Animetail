package eu.kanade.tachiyomi.ui.more

import kotlin.test.Test
import kotlin.test.assertEquals

class LocalMediaBrowserFileMetadataTypeOnlyTest {
    @Test fun keepsTypeWhenOptionalMetadataIsMissing() {
        assertEquals(listOf("MP4"), LocalMediaBrowserFileMetadataPolicy.labels("MP4", null, null))
    }
}